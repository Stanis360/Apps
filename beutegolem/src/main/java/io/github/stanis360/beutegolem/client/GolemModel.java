package io.github.stanis360.beutegolem.client;

import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.entity.GolemEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.EquipmentSlot;

/** Gebaut wie ein Mensch, damit jede Rüstung passt. Die groben Brocken verschwinden unter der Rüstung. */
final class GolemModel extends HumanoidModel<GolemEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Beutegolem.id("golem"), "main");

    private final ModelPart brow;
    private final ModelPart chest;
    private final ModelPart[] shoulders;
    private final ModelPart[] feet;

    GolemModel(ModelPart root) {
        super(root);
        brow = head.getChild("brow");
        chest = body.getChild("chest");
        shoulders = new ModelPart[] {rightArm.getChild("shoulder"), leftArm.getChild("shoulder"), rightArm.getChild("fist"), leftArm.getChild("fist")};
        feet = new ModelPart[] {rightLeg.getChild("foot"), leftLeg.getChild("foot")};
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.ZERO);
        head.addOrReplaceChild("brow", CubeListBuilder.create().texOffs(64, 0).addBox(-4.5f, -7, -5, 9, 2, 3)
                .texOffs(64, 5).addBox(-2.5f, -2.2f, -4.8f, 5, 2, 1), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        var body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4), PartPose.ZERO);
        body.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(64, 8).addBox(-5, -0.5f, -3, 10, 7, 6)
                .texOffs(96, 8).addBox(-1.5f, 1.5f, -3.7f, 3, 3, 1), PartPose.ZERO);
        var right = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3, -2, -2, 4, 12, 4), PartPose.offset(-5, 2, 0));
        right.addOrReplaceChild("shoulder", CubeListBuilder.create().texOffs(64, 21).addBox(-4, -3.5f, -3, 6, 6, 6), PartPose.ZERO);
        right.addOrReplaceChild("fist", CubeListBuilder.create().texOffs(88, 21).addBox(-3.5f, 5.5f, -2.5f, 5, 5, 5), PartPose.ZERO);
        var left = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 48).addBox(-1, -2, -2, 4, 12, 4), PartPose.offset(5, 2, 0));
        left.addOrReplaceChild("shoulder", CubeListBuilder.create().texOffs(64, 33).addBox(-2, -3.5f, -3, 6, 6, 6), PartPose.ZERO);
        left.addOrReplaceChild("fist", CubeListBuilder.create().texOffs(88, 33).addBox(-1.5f, 5.5f, -2.5f, 5, 5, 5), PartPose.ZERO);
        var rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(-1.9f, 12, 0));
        rightLeg.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(64, 45).addBox(-2.3f, 8, -2.8f, 4.6f, 4, 5.5f), PartPose.ZERO);
        var leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 48).addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(1.9f, 12, 0));
        leftLeg.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(88, 45).addBox(-2.3f, 8, -2.8f, 4.6f, 4, 5.5f), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(GolemEntity golem, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        rightArmPose = golem.getMainHandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        leftArmPose = golem.getOffhandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        super.setupAnim(golem, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        brow.visible = golem.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean bare = golem.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        chest.visible = bare;
        for (ModelPart part : shoulders) {
            part.visible = bare;
        }
        for (ModelPart part : feet) {
            part.visible = golem.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        }
    }
}
