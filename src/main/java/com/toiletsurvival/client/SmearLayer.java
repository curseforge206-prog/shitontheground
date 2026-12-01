package com.toiletsurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toiletsurvival.ToiletSurvival;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Disegna le macchie marroni sopra la pelle del giocatore colpito dagli schizzi. */
public class SmearLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(ToiletSurvival.MOD_ID, "textures/entity/smear_player.png");

    public SmearLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !ClientState.SMEARED.containsKey(player.getId())) return;
        renderColoredCutoutModel(this.getParentModel(), TEXTURE, poseStack, buffer, packedLight, player, 1.0f, 1.0f, 1.0f);
    }
}
