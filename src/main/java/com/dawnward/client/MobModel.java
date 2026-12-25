package com.dawnward.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public class MobModel<T extends Entity> extends HierarchicalModel<T> {
    private final ModelPart root, limb0, limb1;
    private final boolean orbit;

    public MobModel(ModelPart root, boolean orbit) {
        this.root = root;
        this.limb0 = root.getChild("limb0");
        this.limb1 = root.getChild("limb1");
        this.orbit = orbit;
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(T entity, float swing, float amount, float age, float yaw, float pitch) {
        if (orbit) {
            limb0.yRot = age * 0.2F;
            limb1.yRot = age * 0.2F;
        } else {
            limb0.xRot = Mth.cos(swing * 0.66F) * amount;
            limb1.xRot = -limb0.xRot;
        }
    }

    public static LayerDefinition hopper() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, -4F, -4F, 8F, 7F, 8F).texOffs(0, 48).addBox(-3F, -2F, -5F, 2F, 2F, 1F).texOffs(0, 48).addBox(1F, -2F, -5F, 2F, 2F, 1F).texOffs(32, 0).addBox(-3F, -9F, 0F, 1F, 5F, 1F).texOffs(32, 0).addBox(2F, -9F, 0F, 1F, 5F, 1F).texOffs(20, 20).addBox(-2F, -1F, 4F, 4F, 3F, 3F).texOffs(32, 8).addBox(-3F, -11F, 0F, 2F, 2F, 2F).texOffs(32, 8).addBox(1F, -11F, 0F, 2F, 2F, 2F).texOffs(0, 48).addBox(-1F, 0F, -5F, 2F, 1F, 1F),
                PartPose.offset(0F, 19F, 0F));
        root.addOrReplaceChild("limb0", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-1F, 0F, -3F, 2F, 2F, 5F),
                PartPose.offset(-3F, 22F, 0F));
        root.addOrReplaceChild("limb1", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-1F, 0F, -3F, 2F, 2F, 5F),
                PartPose.offset(3F, 22F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition golem() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7F, -14F, -4F, 14F, 14F, 8F).texOffs(0, 24).addBox(-4F, -22F, -4F, 8F, 8F, 8F).texOffs(0, 48).addBox(-3F, -19F, -5F, 2F, 1F, 1F).texOffs(0, 48).addBox(1F, -19F, -5F, 2F, 1F, 1F).texOffs(32, 24).addBox(-5F, 0F, -3F, 4F, 10F, 5F).texOffs(32, 24).addBox(1F, 0F, -3F, 4F, 10F, 5F).texOffs(48, 0).addBox(-6F, -18F, 0F, 2F, 4F, 2F).texOffs(48, 0).addBox(3F, -19F, 3F, 3F, 7F, 3F).texOffs(48, 0).addBox(-6F, -20F, 3F, 3F, 8F, 3F).texOffs(48, 0).addBox(-2F, -26F, -1F, 3F, 4F, 3F).texOffs(0, 48).addBox(-2F, -9F, -5F, 4F, 4F, 1F).texOffs(32, 0).addBox(-10F, -17F, -3F, 5F, 5F, 6F).texOffs(32, 0).addBox(5F, -17F, -3F, 5F, 5F, 6F),
                PartPose.offset(0F, 14F, 0F));
        root.addOrReplaceChild("limb0", CubeListBuilder.create()
                .texOffs(44, 40).addBox(-4F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offset(-7F, 2F, 0F));
        root.addOrReplaceChild("limb1", CubeListBuilder.create()
                .texOffs(44, 40).addBox(0F, -1F, -2F, 4F, 16F, 4F),
                PartPose.offset(7F, 2F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition wisp() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, -4F, -4F, 8F, 8F, 8F).texOffs(0, 48).addBox(-3F, -1F, -5F, 2F, 2F, 1F).texOffs(0, 48).addBox(1F, -1F, -5F, 2F, 2F, 1F).texOffs(32, 0).addBox(-2F, 4F, -2F, 4F, 5F, 4F).texOffs(32, 10).addBox(-1F, -9F, -1F, 2F, 5F, 2F).texOffs(32, 10).addBox(-4F, -7F, 0F, 2F, 3F, 2F).texOffs(32, 10).addBox(2F, -7F, 0F, 2F, 3F, 2F).texOffs(20, 20).addBox(-1F, 9F, -1F, 2F, 4F, 2F),
                PartPose.offset(0F, 16F, 0F));
        root.addOrReplaceChild("limb0", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-9F, -3F, -1F, 2F, 6F, 2F),
                PartPose.offset(0F, 16F, 0F));
        root.addOrReplaceChild("limb1", CubeListBuilder.create()
                .texOffs(0, 20).addBox(7F, -3F, -1F, 2F, 6F, 2F),
                PartPose.offset(0F, 16F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
