package net.industrialnexus.steelworks.item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.energy.content.CEComponents;
import net.industrialnexus.energy.content.item.EnergyItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.energy.fabric.EnergyNetworkManager;
import net.industrialnexus.energy.grid.EnergyNetwork;
import net.industrialnexus.energy.grid.GridVertex;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.network.PowerpackAntennaPayload;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.WireCollisions;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A mochila acumuladora ({@code PowerpackItem} do IE): veste-se no peito, ou presa a um peitoral pela bancada, e guarda a
 * energia no capacitor que leva dentro, posto na prancheta. Carrega as ferramentas das mãos e a armadura, até 256 Flux
 * por peça e por tique. Leva duas melhorias: o carregador por indução (o inventário todo, de quatro em quatro tiques), a
 * antena de carga (presa a um fio desencapado acima da cabeça), o eletroímã portátil (puxa os itens soltos em volta) e a
 * bobina de Tesla em miniatura (choque em quem bate de perto). A antena e a bobina não entram juntas.
 */
public class PowerpackItem extends Item implements UpgradeableTool, EnergyItem {
    public static final String TYPE = "POWERPACK";
    /** O que cada peça recebe por tique ({@code ITEM_CHARGE_RATE}); a indução usa o mesmo limite. */
    public static final long ITEM_CHARGE_RATE = Voltages.energy(256);
    /** O que a antena tira do fio por tique ({@code ANTENNA_CHARGE_RATE}). */
    public static final long ANTENNA_CHARGE_RATE = Voltages.energy(32);
    /** Um choque da bobina ({@code TESLA_CONSUMPTION}). */
    public static final long TESLA_CONSUMPTION = Voltages.energy(1024);
    /** Cada item puxado pelo ímã, por tique ({@code MAGNET_CONSUMPTION}). */
    public static final long MAGNET_CONSUMPTION = Voltages.energy(8);
    /** O raio do ímã, em blocos. */
    public static final int MAGNET_RADIUS = 6;
    /** O que o relâmpago do trem a toda a velocidade tira da rede. */
    private static final long LIGHTNING_COST = Voltages.energy(4096);

    /** A ligação em que a antena de cada jogador está presa ({@code PLAYER_ATTACHED_TO}), do lado do servidor. */
    private static final Map<UUID, Connection> ATTACHED = new HashMap<>();

    public PowerpackItem(Properties properties) {
        super(properties.stacksTo(1).equippableUnswappable(EquipmentSlot.CHEST));
    }

    // ── a mochila vestida ──────────────────────────────────────────────────────────────────────

    /** {@code POWERPACK_GETTER}: a mochila no peito, a presa no peitoral, ou nada. Não mexer na presa: é do componente. */
    public static ItemStack worn(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof PowerpackItem) return chest;
        ItemStack attached = chest.get(SWComponents.CONTAINED_POWERPACK.get());
        return attached != null ? attached : ItemStack.EMPTY;
    }

    /**
     * Mexe na mochila vestida: a do peito direto; a presa no peitoral numa cópia, que volta ao componente só se mudou (o
     * IE grava todo tique, e o peitoral iria de novo a todos os clientes a cada tique).
     */
    public static void modifyWorn(LivingEntity entity, Consumer<ItemStack> action) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof PowerpackItem) {
            action.accept(chest);
            return;
        }
        ItemStack attached = chest.get(SWComponents.CONTAINED_POWERPACK.get());
        if (attached == null) return;
        ItemStack pack = attached.copy();
        action.accept(pack);
        if (!ItemStack.matches(attached, pack)) chest.set(SWComponents.CONTAINED_POWERPACK.get(), pack);
    }

    /** {@code onLivingUpdate}: a mochila presa no peitoral também trabalha, a cada tique do jogador. */
    public static void tickAttached(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PowerpackItem) return;
        modifyWorn(player, pack -> tickWornPack(pack, level, player));
    }

    /** Vestir com o uso, só com o peito livre ({@code use}): não troca com o que já está lá. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) return InteractionResult.FAIL;
        player.setItemSlot(EquipmentSlot.CHEST, held.copy());
        if (!level.isClientSide()) player.awardStat(Stats.ITEM_USED.get(this));
        held.setCount(0);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (owner instanceof Player player && slot == EquipmentSlot.CHEST) tickWornPack(stack, level, player);
    }

    /** {@code tickWornPack}. */
    public static void tickWornPack(ItemStack pack, ServerLevel level, Player player) {
        if (!hasStorage(pack)) return;
        ToolUpgrades upgrades = UpgradeableTool.upgrades(pack);
        long energy = EnergyItems.getStored(pack);
        if (energy > 0) {
            long pre = energy;
            for (EquipmentSlot slot : EquipmentSlot.values()) energy -= insertInto(player.getItemBySlot(slot), energy);
            if (upgrades.has(ToolUpgrades.INDUCTION) && player.tickCount % 4 == 0) {
                NonNullList<ItemStack> items = player.getInventory().getNonEquipmentItems();
                int selected = player.getInventory().getSelectedSlot();
                for (int i = 0; i < items.size(); i++) {
                    if (i == selected) continue;
                    energy -= insertInto(items.get(i), energy);
                    if (energy <= 0) break;
                }
            }
            if (pre != energy) EnergyItems.setStored(pack, energy);
        }
        if (upgrades.has(ToolUpgrades.ANTENNA)) antennaTick(pack, level, player);
        if (upgrades.has(ToolUpgrades.MAGNET) && energy >= MAGNET_CONSUMPTION) magnetTick(pack, level, player);
    }

    /** {@code insertInto}: só itens de energia, nem outra mochila nem bloco (o capacitor carregado na mão). */
    private static long insertInto(ItemStack stack, long max) {
        if (stack.isEmpty() || !EnergyItems.isEnergyItem(stack) || stack.getItem() instanceof PowerpackItem
                || stack.getItem() instanceof BlockItem) {
            return 0;
        }
        return EnergyItems.charge(stack, Math.min(max, ITEM_CHARGE_RATE), Voltages.LOW, false);
    }

    // ── a antena ─────────────────────────────────────────────────────────────────────────────

    /** A ligação em que a antena do jogador está presa, para as provas. */
    public static @Nullable Connection attachedWire(Player player) {
        return ATTACHED.get(player.getUUID());
    }

    /**
     * {@code handleAntennaTick}: com os pés no chão (ou num carrinho nos trilhos), a antena prende no fio desencapado
     * pouco inclinado que passa quatro blocos acima dos pés e tira dele até 32 Flux por tique, da fonte da rede com mais
     * para dar; solta quando a ponta (2,5 acima dos pés) passa das pontas do fio ou fica a mais de √8 dele.
     */
    private static void antennaTick(ItemStack pack, ServerLevel level, Player player) {
        Entity root = player.getRootVehicle();
        boolean grounded = root.onGround();
        if (!grounded && root instanceof AbstractMinecart minecart
                && level.getBlockState(minecart.getCurrentBlockPosOrRailBelow()).is(BlockTags.RAILS)) {
            grounded = true;
        }
        if (!grounded) return;
        UUID id = player.getUUID();
        Connection attached = ATTACHED.get(id);
        if (attached != null) {
            Connection.CatenaryData catenary = attached.catenary();
            Vec3 tip = player.position().add(0.0, 2.5, 0.0);
            Vec3 ap = tip.subtract(attached.worldStart());
            double orthLength = ap.dot(catenary.delta()) / catenary.delta().dot(catenary.delta());
            Vec3 catPoint = attached.point(orthLength, attached.endA()).add(Vec3.atLowerCornerOf(attached.endA().pos()));
            double dist = tip.subtract(catPoint).lengthSqr();
            if (orthLength < 0.0 || orthLength > 1.0 || dist >= 8.0) {
                ATTACHED.remove(id);
                broadcast(level, new PowerpackAntennaPayload(id, true, attached.endA().pos(), attached.endB().pos()));
            } else {
                bestSource(level, attached).ifPresent(source -> {
                    long charge = Math.min(source.availablePower(), ANTENNA_CHARGE_RATE);
                    charge = EnergyItems.charge(pack, charge, Integer.MAX_VALUE, false);
                    if (charge > 0) source.drawPower(charge);
                });
            }
            return;
        }
        for (WireCollisions.Segment segment : WireNetwork.get(level).collisions().at(player.getOnPos().above(4))) {
            Connection connection = segment.connection();
            if (!connection.type().shocking()) continue;
            Connection.CatenaryData catenary = connection.catenary();
            Vec3 delta = catenary.delta();
            double angle = catenary.vertical() ? 1.0 : delta.y / Math.sqrt(delta.x * delta.x + delta.z * delta.z);
            if (Math.abs(angle) >= 0.5) continue;
            ATTACHED.put(id, connection);
            broadcast(level, new PowerpackAntennaPayload(id, false, connection.endA().pos(), connection.endB().pos()));
            // o carrinho a mais de 2 blocos por tique: um relâmpago e dois rastros de fogo, se a rede tiver 4.096 Flux
            if (player.getVehicle() instanceof AbstractMinecart minecart && minecart.getDeltaMovement().lengthSqr() > 4.0) {
                bestSource(level, connection).ifPresent(source -> {
                    if (source.availablePower() < LIGHTNING_COST) return;
                    source.drawPower(LIGHTNING_COST);
                    LightningBolt bolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
                    if (bolt != null) {
                        bolt.snapTo(player.getX(), player.getY(), player.getZ());
                        level.addFreshEntity(bolt);
                    }
                    Vec3 dir = minecart.getDeltaMovement().normalize();
                    Vec3 orth = dir.yRot((float) Math.toRadians(90.0));
                    Vec3 off = dir.scale(0.125);
                    Vec3 left = minecart.position().add(orth.scale(0.625));
                    Vec3 right = minecart.position().add(orth.scale(-0.625));
                    for (int i = 0; i < 80; i++) {
                        left = left.add(off);
                        right = right.add(off);
                        level.sendParticles(ParticleTypes.FLAME, left.x, left.y, left.z, 0, 0.0, 0.0, 0.0, 1.0);
                        level.sendParticles(ParticleTypes.FLAME, right.x, right.y, right.z, 0, 0.0, 0.0, 0.0, 1.0);
                    }
                });
            }
            return;
        }
    }

    /**
     * {@code findBestSource}: a fonte da rede do fio com mais para dar agora. A rede do fio é a que passa pelas duas
     * pontas (num transformador, cada lado é uma rede).
     */
    private static Optional<EnergySource> bestSource(ServerLevel level, Connection connection) {
        EnergySource best = null;
        long bestPower = 0;
        long endB = connection.endB().pos().asLong();
        for (EnergyNetwork<Long> network : EnergyNetworkManager.get(level).networksAt(connection.endA().pos())) {
            if (!network.positions().contains(endB)) continue;
            for (GridVertex<Long> vertex : network.vertices()) {
                if (vertex.node() instanceof EnergySource source) {
                    long power = source.availablePower();
                    if (power > bestPower) {
                        best = source;
                        bestPower = power;
                    }
                }
            }
        }
        return Optional.ofNullable(best);
    }

    private static void broadcast(ServerLevel level, PowerpackAntennaPayload payload) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) ServerPlayNetworking.send(player, payload);
    }

    // ── o ímã ────────────────────────────────────────────────────────────────────────────────

    /**
     * {@code handleMagnetTick}: os itens soltos num raio de 6 blocos, sem espera para apanhar e sem marca de outro ímã,
     * vêm na direção do jogador, 8 Flux cada um por tique; o item marcado pela primeira vez faz o som do eletroímã.
     */
    private static void magnetTick(ItemStack pack, ServerLevel level, Player player) {
        String self = player.getStringUUID();
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(MAGNET_RADIUS), item -> {
            if (item.hasPickUpDelay()) return false;
            String source = item.getAttachedOrElse(ElectromagnetBlockEntity.MAGNET_SOURCE, "");
            return source.isEmpty() || source.equals(self);
        });
        for (ItemEntity item : items) {
            if (item.distanceTo(player) <= 0.001) continue;
            // {@code extractEnergy(8, false) >= 8}: com menos de 8, o resto se gasta e o item fica
            long stored = EnergyItems.getStored(pack);
            long taken = Math.min(stored, MAGNET_CONSUMPTION);
            if (taken > 0) EnergyItems.setStored(pack, stored - taken);
            if (taken < MAGNET_CONSUMPTION) continue;
            if (!item.hasAttached(ElectromagnetBlockEntity.MAGNET_SOURCE)) {
                item.playSound(ElectromagnetBlockEntity.SOUND, (float) (0.125 + player.getRandom().nextDouble() * 0.25), 1.0F);
                item.setAttached(ElectromagnetBlockEntity.MAGNET_SOURCE, self);
            }
            Vec3 dist = player.position().subtract(item.position());
            Vec3 toPlayer = new Vec3(Math.min(dist.x, 1.0), Math.min(dist.y, 1.0), Math.min(dist.z, 1.0)).subtract(player.getDeltaMovement());
            item.setDeltaMovement(toPlayer.scale(0.2));
        }
    }

    // ── a bobina de Tesla ────────────────────────────────────────────────────────────────────

    /**
     * {@code onLivingAttacked} do IE: quem bate de perto (menos de 2 blocos) no jogador com a bobina leva um choque de
     * meia força de 2 a 5, e atordoado por 3 segundos se o choque passou da roupa; 1.024 Flux por choque.
     */
    public static void onAttacked(Player player, DamageSource source) {
        if (!(player.level() instanceof ServerLevel level)) return;
        ItemStack worn = worn(player);
        if (worn.isEmpty() || !UpgradeableTool.upgrades(worn).has(ToolUpgrades.TESLA)) return;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker.distanceToSqr(player) >= 4.0) return;
        if (!hasStorage(worn) || EnergyItems.getStored(worn) < TESLA_CONSUMPTION) return;
        modifyWorn(player, pack -> EnergyItems.setStored(pack, EnergyItems.getStored(pack) - TESLA_CONSUMPTION));
        RandomSource random = player.getRandom();
        float damage = ElectricEquipment.strike(attacker, 2 + random.nextInt(4), ElectricEquipment.TESLA_LOW);
        if (damage > 0.0F) {
            attacker.hurtServer(level, level.damageSources().source(TeslaCoilBlockEntity.TESLA), damage);
            attacker.addEffect(new MobEffectInstance(SWEffects.stunned(), 60));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), RailgunItem.SPARK, SoundSource.BLOCKS, 2.5F,
                0.5F + random.nextFloat());
    }

    // ── o capacitor e a energia ──────────────────────────────────────────────────────────────

    /** O que entra na casa do capacitor: os acumuladores de baixa, média e alta tensão, e o criativo. */
    public static boolean isCapacitor(ItemStack stack) {
        return stack.getItem() instanceof BlockItem block && block.getBlock() instanceof CapacitorBlock;
    }

    /** {@code getCapacitorStatic}: o capacitor dentro da mochila (uma cópia), ou nada. */
    public static ItemStack capacitor(ItemStack pack) {
        ItemStack capacitor = ToolContents.get(pack, 0);
        return isCapacitor(capacitor) ? capacitor : ItemStack.EMPTY;
    }

    /** {@code getBannerStatic}: o estandarte da casa de cima. */
    public static ItemStack banner(ItemStack pack) {
        ItemStack banner = ToolContents.get(pack, 1);
        return banner.getItem() instanceof BannerItem ? banner : ItemStack.EMPTY;
    }

    private static CapacitorBlock.@Nullable Tier tier(ItemStack pack) {
        ItemStack capacitor = capacitor(pack);
        return capacitor.isEmpty() ? null : ((CapacitorBlock) ((BlockItem) capacitor.getItem()).getBlock()).tier();
    }

    /**
     * Se a mochila tem onde guardar: um capacitor de baixa, média ou alta. O criativo entra na casa mas, como no IE, não
     * tem energia de item, e a mochila com ele não faz nada.
     */
    public static boolean hasStorage(ItemStack pack) {
        CapacitorBlock.Tier tier = tier(pack);
        return tier != null && !tier.creative();
    }

    @Override
    public long energyCapacity(ItemStack stack) {
        CapacitorBlock.Tier tier = tier(stack);
        return tier == null || tier.creative() ? 0L : Voltages.energy(tier.storage());
    }

    /** O capacitor como item não limita a passagem. */
    @Override
    public long transferLimit(ItemStack stack) {
        return energyCapacity(stack);
    }

    @Override
    public int voltage(ItemStack stack) {
        return Voltages.LOW;
    }

    @Override
    public boolean canCharge(ItemStack stack) {
        return hasStorage(stack);
    }

    @Override
    public boolean canDischarge(ItemStack stack) {
        return hasStorage(stack);
    }

    /** A energia fica no capacitor, como a do bloco desmontado. */
    @Override
    public long storedEnergy(ItemStack stack) {
        ItemStack capacitor = capacitor(stack);
        return capacitor.isEmpty() ? 0L : capacitor.getOrDefault(CEComponents.STORED_ENERGY.get(), 0L);
    }

    @Override
    public void setStoredEnergy(ItemStack stack, long energy) {
        ItemStack capacitor = capacitor(stack);
        if (capacitor.isEmpty()) return;
        if (energy > 0) capacitor.set(CEComponents.STORED_ENERGY.get(), energy);
        else capacitor.remove(CEComponents.STORED_ENERGY.get());
        ToolContents.set(stack, 0, capacitor);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        long capacity = energyCapacity(stack);
        if (capacity > 0) {
            String stored = EnergyItems.getStored(stack) / Voltages.energy(1) + "/" + capacity / Voltages.energy(1);
            tooltip.accept(Component.translatable("desc.industrialnexus.info.energyStored", stored).withStyle(ChatFormatting.GRAY));
        }
    }

    // ── prancheta ────────────────────────────────────────────────────────────────────────────

    @Override
    public String upgradeType() {
        return TYPE;
    }

    @Override
    public int toolSlots() {
        return 4;
    }

    /** O capacitor, o estandarte e as duas melhorias, nas posições do IE. */
    @Override
    public List<Spec> workbenchSlots(ItemStack tool) {
        return List.of(new Spec(98, 22, PowerpackItem::isCapacitor, null),
                new Spec(134, 22, stack -> stack.getItem() instanceof BannerItem, null),
                new Spec(79, 52, stack -> true, TYPE), new Spec(117, 52, stack -> true, TYPE));
    }
}
