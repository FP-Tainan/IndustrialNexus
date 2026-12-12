package net.industrialnexus.steelworks.entity;

import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;

/** Entidade que reage ao campo da bobina de Tesla ({@code ITeslaEntity}): a lâmpada fluorescente posta. */
public interface TeslaEntity {
    /** Um pulso da bobina chegou até aqui sem ser o alvo do raio. */
    void onTeslaHit(TeslaCoilBlockEntity coil, boolean lowPower);
}
