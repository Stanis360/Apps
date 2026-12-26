package io.github.stanis360.waldriese.client;

import io.github.stanis360.waldriese.Waldriese;
import io.github.stanis360.waldriese.entity.GiantEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Ein laufender Baum: Stamm als Bauch, Wurzeln als Füße, Krone auf dem Kopf und ein Korb auf dem Rücken.
 * Das Wort hinter jedem Quader sagt {@code tools/assets.py}, womit es die Fläche in der Textur bemalt. */
final class GiantModel extends HierarchicalModel<GiantEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Waldriese.id("giant"), "main");

    private final ModelPart root;
    final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] crowns = new ModelPart[5];
    private final ModelPart lids;
    private final ModelPart mushrooms;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightHand;
    private final ModelPart leftHand;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    GiantModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        for (int i = 0; i < crowns.length; i++) {
            crowns[i] = head.getChild("crown" + i);
        }
        lids = head.getChild("lids");
        mushrooms = body.getChild("mushrooms");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        rightHand = rightArm.getChild("hand");
        leftHand = leftArm.getChild("hand");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7, -15, -5, 14, 15, 10) // trunk
                .texOffs(48, 0).addBox(-8, -16, -6, 16, 4, 12) // moss
                .texOffs(24, 50).addBox(-5, -13, 5, 10, 12, 6) // basket
                .texOffs(64, 44).addBox(-5.5f, -14, 4.7f, 11, 2, 7), // rim
                PartPose.offset(0, 14, 0));
        body.addOrReplaceChild("mushrooms", CubeListBuilder.create()
                .texOffs(100, 16).addBox(4.5f, -19.5f, -5, 3, 2, 3) // cap
                .texOffs(112, 16).addBox(5.5f, -17.8f, -4, 1, 2, 1) // stalk
                .texOffs(100, 16).addBox(-8.7f, -9, -4, 3, 2, 3) // cap
                .texOffs(100, 16).addBox(-8.2f, -6, -1, 3, 2, 3), // cap
                PartPose.ZERO);
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 25).addBox(-5, -9, -5, 10, 10, 9) // face
                .texOffs(48, 16).addBox(-5.5f, -8, -6, 11, 2, 2) // moss
                .texOffs(74, 16).addBox(-1, -5, -8, 2, 2, 3) // nose
                .texOffs(48, 20).addBox(-4, 0, -5.7f, 8, 5, 3), // beard
                PartPose.offset(0, -14, -4));
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                .texOffs(56, 53).addBox(-4.1f, -6.1f, -5.4f, 3, 3, 1) // lid
                .texOffs(56, 53).addBox(1.1f, -6.1f, -5.4f, 3, 3, 1), // lid
                PartPose.ZERO);
        head.addOrReplaceChild("crown0", CubeListBuilder.create()
                .texOffs(112, 19).addBox(-0.5f, -14, -0.5f, 1, 5, 1) // twig
                .texOffs(0, 72).addBox(-5.5f, -14.5f, -2, 5, 1, 4) // leaf
                .texOffs(0, 72).addBox(0.5f, -16, -2, 5, 1, 4), // leaf
                PartPose.ZERO);
        head.addOrReplaceChild("crown1", CubeListBuilder.create()
                .texOffs(0, 72).addBox(-6, -13, -5.5f, 12, 5, 11) // leaf
                .texOffs(0, 72).addBox(-3.5f, -17, -3, 7, 4, 7), // leaf
                PartPose.ZERO);
        head.addOrReplaceChild("crown2", CubeListBuilder.create()
                .texOffs(0, 72).addBox(-8.5f, -14, -7, 17, 6, 15) // leaf
                .texOffs(0, 72).addBox(-5, -19, -4, 11, 5, 10), // leaf
                PartPose.ZERO);
        head.addOrReplaceChild("crown3", CubeListBuilder.create()
                .texOffs(0, 72).addBox(-10, -15, -8, 20, 7, 18) // leaf
                .texOffs(0, 72).addBox(-8, -21, -5, 14, 6, 13) // leaf
                .texOffs(0, 72).addBox(-3, -25, -2, 8, 4, 8) // leaf
                .texOffs(92, 16).addBox(-9.5f, -8, -5, 1, 6, 1) // twig
                .texOffs(92, 16).addBox(8.5f, -8, -4, 1, 6, 1), // twig
                PartPose.ZERO);
        head.addOrReplaceChild("crown4", CubeListBuilder.create()
                .texOffs(0, 72).addBox(-12, -16, -9, 20, 7, 18) // leaf
                .texOffs(0, 72).addBox(-3, -19, -7, 17, 7, 18) // leaf
                .texOffs(0, 72).addBox(-9, -24, -6, 18, 7, 16) // leaf
                .texOffs(0, 72).addBox(-5, -29, -3, 11, 5, 10) // leaf
                .texOffs(116, 16).addBox(-11, -7, -7, 2, 3, 2) // fruit
                .texOffs(116, 16).addBox(10, -9, -5, 2, 3, 2) // fruit
                .texOffs(116, 16).addBox(-9, -7, 6, 2, 3, 2) // fruit
                .texOffs(116, 16).addBox(11, -10, 7, 2, 3, 2) // fruit
                .texOffs(92, 16).addBox(-10.5f, -10, -6.5f, 1, 3, 1) // twig
                .texOffs(92, 16).addBox(10.5f, -12, -4.5f, 1, 3, 1) // twig
                .texOffs(92, 16).addBox(-8.5f, -10, 6.5f, 1, 3, 1) // twig
                .texOffs(92, 16).addBox(11.5f, -13, 7.5f, 1, 3, 1) // twig
                .texOffs(100, 21).addBox(-6, -25, -7, 2, 2, 2) // flower
                .texOffs(100, 21).addBox(3, -22, -8, 2, 2, 2) // flower
                .texOffs(100, 21).addBox(-11, -18, -10, 2, 2, 2) // flower
                .texOffs(100, 21).addBox(8, -26, 2, 2, 2, 2) // flower
                .texOffs(100, 21).addBox(12, -20, -4, 2, 2, 2), // flower
                PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition arm = body.addOrReplaceChild(side < 0 ? "right_arm" : "left_arm", CubeListBuilder.create()
                    .texOffs(44, 28).addBox(-2.5f, -2, -2.5f, 5, 12, 5) // bark
                    .texOffs(88, 28).addBox(-3.5f, -4, -3.5f, 7, 4, 7), // moss
                    PartPose.offset(side * 9.5f, -11.5f, -0.5f));
            arm.addOrReplaceChild("hand", CubeListBuilder.create()
                    .texOffs(64, 28).addBox(-3, 0, -3, 6, 10, 6) // bark
                    .texOffs(88, 16).addBox(-2.7f, 9.5f, -3, 1, 4, 1) // twig
                    .texOffs(88, 16).addBox(-0.5f, 9.5f, -3.2f, 1, 4, 1) // twig
                    .texOffs(88, 16).addBox(1.7f, 9.5f, -3, 1, 4, 1) // twig
                    .texOffs(88, 16).addBox(side * -2.4f - 0.5f, 9, 1, 1, 4, 1), // twig
                    PartPose.offset(0, 9, 0));
            root.addOrReplaceChild(side < 0 ? "right_leg" : "left_leg", CubeListBuilder.create()
                    .texOffs(0, 44).addBox(-3, 0, -3, 6, 10, 6) // bark
                    .texOffs(24, 44).addBox(-3.5f, 7, -5, 7, 3, 3), // root
                    PartPose.offset(side * 3.8f, 14, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GiantEntity giant, float stride, float swing, float age, float partial, float unused) {
        root.getAllParts().forEach(ModelPart::resetPose);
        int stage = giant.stage();
        for (int i = 0; i < crowns.length; i++) {
            crowns[i].visible = i == stage;
        }
        mushrooms.visible = stage >= 2;
        lids.visible = giant.doing() == GiantEntity.Doing.SIT;

        float step = Mth.cos(stride);
        rightLeg.xRot = step * 0.75f * swing;
        leftLeg.xRot = -step * 0.75f * swing;
        rightArm.xRot = -step * 0.55f * swing;
        leftArm.xRot = step * 0.55f * swing;
        rightHand.xRot = leftHand.xRot = -0.25f - 0.15f * swing;
        body.zRot = Mth.sin(stride) * 0.07f * swing;
        body.y += Math.abs(Mth.sin(stride)) * -0.9f * swing;
        body.xRot = 0.06f + 0.05f * swing;
        float breath = Mth.sin(age * 0.06f);
        rightArm.zRot = 0.1f + breath * 0.025f;
        leftArm.zRot = -rightArm.zRot;
        head.yRot = Mth.sin(age * 0.023f) * 0.35f * (1 - swing);
        head.xRot = breath * 0.03f - body.xRot;
        crowns[stage].zRot = Mth.sin(age * 0.05f) * 0.02f + body.zRot * 0.5f;

        float done = giant.progress(partial);
        switch (giant.doing()) {
            case PULL -> pull(done, age);
            case HAND -> {
                float bend = Mth.sin(done * Mth.PI);
                body.xRot += bend * 0.75f;
                head.xRot -= bend * 0.4f;
                rightArm.xRot = -bend * 1.3f;
                leftArm.xRot = -bend * 1.3f;
                rightArm.zRot += Mth.sin(done * Mth.TWO_PI) * 0.4f;
                leftArm.zRot += Mth.sin(done * Mth.TWO_PI) * 0.4f;
            }
            case UNLOAD -> {
                float reach = 0.5f + 0.5f * Mth.sin(age * 0.35f);
                body.xRot += 0.25f;
                rightArm.xRot = -0.6f - reach * 0.7f;
                leftArm.xRot = -1.3f + reach * 0.7f;
            }
            default -> { }
        }

        float sitting = giant.sitting(partial);
        if (sitting > 0.01f) {
            body.y += 7.5f * sitting;
            rightLeg.y += 7 * sitting;
            leftLeg.y += 7 * sitting;
            rightLeg.xRot = Mth.lerp(sitting, rightLeg.xRot, -1.45f);
            leftLeg.xRot = Mth.lerp(sitting, leftLeg.xRot, -1.45f);
            rightLeg.yRot = 0.3f * sitting;
            leftLeg.yRot = -0.3f * sitting;
            head.xRot += (0.28f + breath * 0.04f) * sitting;
            head.yRot *= 1 - sitting;
            rightArm.xRot = Mth.lerp(sitting, rightArm.xRot, -0.55f);
            leftArm.xRot = Mth.lerp(sitting, leftArm.xRot, -0.55f);
        }
    }

    /** Bücken und zupacken, hochreißen, über die Schulter in den Korb. */
    private void pull(float done, float age) {
        float grab = Mth.clamp(done / 0.25f, 0, 1);
        float rip = Mth.clamp((done - 0.36f) / 0.24f, 0, 1);
        float stow = Mth.clamp((done - 0.72f) / 0.28f, 0, 1);
        grab = grab * grab * (3 - 2 * grab);
        rip = rip * rip * (3 - 2 * rip);
        float strain = grab * (1 - rip) * Mth.sin(age * 1.6f) * 0.04f;
        body.xRot += (grab * 0.7f - rip * 0.95f) * (1 - stow) + strain;
        head.xRot -= grab * 0.35f * (1 - rip);
        float arms = -1.15f * grab - 1.75f * rip;
        rightArm.xRot = arms * (1 - stow) + strain;
        leftArm.xRot = arms * (1 - stow) - strain;
        rightArm.zRot -= grab * 0.22f * (1 - stow);
        leftArm.zRot += grab * 0.22f * (1 - stow);
        rightHand.xRot = leftHand.xRot = -0.3f * (1 - rip);
        rightLeg.xRot = -0.25f * grab * (1 - stow);
        leftLeg.xRot = 0.25f * grab * (1 - stow);
    }
}
