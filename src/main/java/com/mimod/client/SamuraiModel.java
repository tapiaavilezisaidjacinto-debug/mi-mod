package com.mimod.client;

// Generado a partir de la definicion de cubos de la armadura
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

public final class SamuraiModel {
    private SamuraiModel() {}

    private static MeshDefinition empty() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.000F, 2.000F, 0.000F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.000F, 2.000F, 0.000F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.900F, 12.000F, 0.000F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.900F, 12.000F, 0.000F));
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return mesh;
    }

    public static LayerDefinition helmet() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        root.getChild("head").addOrReplaceChild("c0", CubeListBuilder.create().texOffs(0, 0).addBox(-4.700F, -9.400F, -4.700F, 9.400F, 3.000F, 9.400F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c1", CubeListBuilder.create().texOffs(0, 26).addBox(-3.800F, -10.400F, -3.800F, 7.600F, 1.000F, 7.600F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c2", CubeListBuilder.create().texOffs(137, 36).addBox(-2.400F, -11.000F, -2.400F, 4.800F, 0.600F, 4.800F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c3", CubeListBuilder.create().texOffs(188, 44).addBox(-0.800F, -11.400F, -0.800F, 1.600F, 0.400F, 1.600F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c4", CubeListBuilder.create().texOffs(224, 44).addBox(-4.900F, -6.600F, -5.000F, 9.800F, 0.800F, 0.800F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c5", CubeListBuilder.create().texOffs(158, 44).addBox(-4.600F, -6.200F, -6.200F, 9.200F, 0.600F, 1.600F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c6", CubeListBuilder.create().texOffs(0, 36).addBox(-4.600F, -5.800F, 3.900F, 9.200F, 6.000F, 0.900F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c7", CubeListBuilder.create().texOffs(81, 0).addBox(-4.800F, -6.400F, -1.600F, 0.700F, 5.400F, 6.200F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c8", CubeListBuilder.create().texOffs(96, 0).addBox(4.100F, -6.400F, -1.600F, 0.700F, 5.400F, 6.200F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c9", CubeListBuilder.create().texOffs(0, 14).addBox(0.000F, 0.000F, -3.200F, 0.900F, 2.700F, 7.800F),
                PartPose.offsetAndRotation(4.600F, -6.600F, 0.000F, 0.000F, 0.000F, -0.349F));
        root.getChild("head").addOrReplaceChild("c10", CubeListBuilder.create().texOffs(19, 14).addBox(-0.900F, 0.000F, -3.200F, 0.900F, 2.700F, 7.800F),
                PartPose.offsetAndRotation(-4.600F, -6.600F, 0.000F, 0.000F, 0.000F, 0.349F));
        root.getChild("head").addOrReplaceChild("c11", CubeListBuilder.create().texOffs(0, 44).addBox(-4.400F, 0.000F, 0.000F, 8.800F, 2.600F, 0.800F),
                PartPose.offsetAndRotation(0.000F, -6.400F, 4.600F, 0.244F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c12", CubeListBuilder.create().texOffs(38, 14).addBox(0.000F, 0.000F, -3.200F, 0.900F, 2.700F, 7.800F),
                PartPose.offsetAndRotation(5.300F, -4.600F, 0.000F, 0.000F, 0.000F, -0.489F));
        root.getChild("head").addOrReplaceChild("c13", CubeListBuilder.create().texOffs(57, 14).addBox(-0.900F, 0.000F, -3.200F, 0.900F, 2.700F, 7.800F),
                PartPose.offsetAndRotation(-5.300F, -4.600F, 0.000F, 0.000F, 0.000F, 0.489F));
        root.getChild("head").addOrReplaceChild("c14", CubeListBuilder.create().texOffs(21, 44).addBox(-4.750F, 0.000F, 0.000F, 9.500F, 2.600F, 0.800F),
                PartPose.offsetAndRotation(0.000F, -4.400F, 5.020F, 0.342F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c15", CubeListBuilder.create().texOffs(76, 14).addBox(0.000F, 0.000F, -3.200F, 0.900F, 2.700F, 7.800F),
                PartPose.offsetAndRotation(6.000F, -2.600F, 0.000F, 0.000F, 0.000F, -0.628F));
        root.getChild("head").addOrReplaceChild("c16", CubeListBuilder.create().texOffs(95, 14).addBox(-0.900F, 0.000F, -3.200F, 0.900F, 2.700F, 7.800F),
                PartPose.offsetAndRotation(-6.000F, -2.600F, 0.000F, 0.000F, 0.000F, 0.628F));
        root.getChild("head").addOrReplaceChild("c17", CubeListBuilder.create().texOffs(43, 44).addBox(-5.100F, 0.000F, 0.000F, 10.200F, 2.600F, 0.800F),
                PartPose.offsetAndRotation(0.000F, -2.400F, 5.440F, 0.440F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c18", CubeListBuilder.create().texOffs(218, 36).addBox(-1.800F, -9.600F, -5.600F, 3.600F, 3.600F, 0.800F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c19", CubeListBuilder.create().texOffs(247, 44).addBox(1.400F, -8.000F, -5.400F, 2.300F, 1.100F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c20", CubeListBuilder.create().texOffs(0, 49).addBox(-3.700F, -8.000F, -5.400F, 2.300F, 1.100F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c21", CubeListBuilder.create().texOffs(79, 44).addBox(2.700F, -10.300F, -5.350F, 1.500F, 2.900F, 0.450F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c22", CubeListBuilder.create().texOffs(84, 44).addBox(-4.200F, -10.300F, -5.350F, 1.500F, 2.900F, 0.450F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c23", CubeListBuilder.create().texOffs(67, 44).addBox(3.300F, -12.700F, -5.400F, 1.700F, 2.900F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c24", CubeListBuilder.create().texOffs(73, 44).addBox(-5.000F, -12.700F, -5.400F, 1.700F, 2.900F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c25", CubeListBuilder.create().texOffs(89, 44).addBox(4.100F, -15.000F, -5.350F, 1.700F, 2.800F, 0.450F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c26", CubeListBuilder.create().texOffs(95, 44).addBox(-5.800F, -15.000F, -5.350F, 1.700F, 2.800F, 0.450F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c27", CubeListBuilder.create().texOffs(196, 44).addBox(4.600F, -16.000F, -5.400F, 2.400F, 1.400F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c28", CubeListBuilder.create().texOffs(203, 44).addBox(-7.000F, -16.000F, -5.400F, 2.400F, 1.400F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c29", CubeListBuilder.create().texOffs(21, 49).addBox(6.400F, -16.600F, -5.400F, 1.200F, 1.000F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c30", CubeListBuilder.create().texOffs(26, 49).addBox(-7.600F, -16.600F, -5.400F, 1.200F, 1.000F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("head").addOrReplaceChild("c31", CubeListBuilder.create().texOffs(195, 26).addBox(-0.350F, 0.000F, -0.300F, 0.700F, 7.200F, 0.600F),
                PartPose.offsetAndRotation(3.900F, -5.800F, -4.600F, 0.000F, 0.000F, 0.541F));
        root.getChild("head").addOrReplaceChild("c32", CubeListBuilder.create().texOffs(199, 26).addBox(-0.350F, 0.000F, -0.300F, 0.700F, 7.200F, 0.600F),
                PartPose.offsetAndRotation(-3.900F, -5.800F, -4.600F, 0.000F, 0.000F, -0.541F));
        root.getChild("head").addOrReplaceChild("c33", CubeListBuilder.create().texOffs(181, 44).addBox(-1.000F, -0.400F, -5.000F, 2.000F, 1.400F, 0.800F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition chestplate() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        root.getChild("body").addOrReplaceChild("c0", CubeListBuilder.create().texOffs(149, 0).addBox(-4.600F, 0.000F, -2.700F, 9.200F, 6.000F, 5.400F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c1", CubeListBuilder.create().texOffs(156, 14).addBox(-4.400F, 6.000F, -2.600F, 8.800F, 3.600F, 5.200F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c2", CubeListBuilder.create().texOffs(200, 36).addBox(-4.000F, 0.600F, -3.200F, 8.000F, 4.000F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c3", CubeListBuilder.create().texOffs(120, 36).addBox(-3.600F, 0.400F, 2.700F, 7.200F, 5.600F, 0.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c4", CubeListBuilder.create().texOffs(139, 44).addBox(-1.000F, -0.400F, -4.000F, 2.000F, 1.800F, 0.900F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c5", CubeListBuilder.create().texOffs(7, 49).addBox(0.000F, -0.400F, -3.800F, 2.000F, 1.000F, 0.600F),
                PartPose.offsetAndRotation(0.800F, 0.300F, 0.000F, 0.000F, 0.000F, 0.244F));
        root.getChild("body").addOrReplaceChild("c6", CubeListBuilder.create().texOffs(14, 49).addBox(-2.000F, -0.400F, -3.800F, 2.000F, 1.000F, 0.600F),
                PartPose.offsetAndRotation(-0.800F, 0.300F, 0.000F, 0.000F, 0.000F, -0.244F));
        root.getChild("body").addOrReplaceChild("c7", CubeListBuilder.create().texOffs(158, 36).addBox(-0.400F, 0.000F, -3.800F, 0.800F, 4.400F, 0.500F),
                PartPose.offsetAndRotation(0.700F, 1.200F, 0.000F, 0.000F, 0.000F, -0.087F));
        root.getChild("body").addOrReplaceChild("c8", CubeListBuilder.create().texOffs(162, 36).addBox(-0.400F, 0.000F, -3.800F, 0.800F, 4.400F, 0.500F),
                PartPose.offsetAndRotation(-0.700F, 1.200F, 0.000F, 0.000F, 0.000F, 0.087F));
        root.getChild("body").addOrReplaceChild("c9", CubeListBuilder.create().texOffs(146, 44).addBox(0.400F, 5.400F, -4.000F, 1.300F, 1.800F, 0.800F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c10", CubeListBuilder.create().texOffs(152, 44).addBox(-1.700F, 5.400F, -4.000F, 1.300F, 1.800F, 0.800F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("right_arm").addOrReplaceChild("c11", CubeListBuilder.create().texOffs(39, 0).addBox(-3.400F, -2.400F, -2.500F, 4.700F, 7.400F, 5.000F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("right_arm").addOrReplaceChild("c12", CubeListBuilder.create().texOffs(203, 26).addBox(-3.300F, 5.000F, -2.400F, 4.500F, 2.400F, 4.800F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("right_arm").addOrReplaceChild("c13", CubeListBuilder.create().texOffs(109, 26).addBox(-3.600F, 7.400F, -2.600F, 5.000F, 2.800F, 5.200F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("right_arm").addOrReplaceChild("c14", CubeListBuilder.create().texOffs(153, 26).addBox(-3.600F, 0.000F, -3.100F, 3.600F, 1.600F, 6.200F),
                PartPose.offsetAndRotation(-0.800F, -3.200F, 0.000F, 0.000F, 0.000F, 0.175F));
        root.getChild("right_arm").addOrReplaceChild("c15", CubeListBuilder.create().texOffs(208, 0).addBox(-3.900F, 1.400F, -3.200F, 3.900F, 4.400F, 6.400F),
                PartPose.offsetAndRotation(-0.800F, -3.200F, 0.000F, 0.000F, 0.000F, 0.175F));
        root.getChild("right_arm").addOrReplaceChild("c16", CubeListBuilder.create().texOffs(65, 26).addBox(-4.200F, 5.600F, -3.100F, 4.200F, 1.800F, 6.200F),
                PartPose.offsetAndRotation(-0.800F, -3.200F, 0.000F, 0.000F, 0.000F, 0.175F));
        root.getChild("left_arm").addOrReplaceChild("c17", CubeListBuilder.create().texOffs(60, 0).addBox(-1.300F, -2.400F, -2.500F, 4.700F, 7.400F, 5.000F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("left_arm").addOrReplaceChild("c18", CubeListBuilder.create().texOffs(223, 26).addBox(-1.200F, 5.000F, -2.400F, 4.500F, 2.400F, 4.800F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("left_arm").addOrReplaceChild("c19", CubeListBuilder.create().texOffs(131, 26).addBox(-1.400F, 7.400F, -2.600F, 5.000F, 2.800F, 5.200F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("left_arm").addOrReplaceChild("c20", CubeListBuilder.create().texOffs(174, 26).addBox(0.000F, 0.000F, -3.100F, 3.600F, 1.600F, 6.200F),
                PartPose.offsetAndRotation(0.800F, -3.200F, 0.000F, 0.000F, 0.000F, -0.175F));
        root.getChild("left_arm").addOrReplaceChild("c21", CubeListBuilder.create().texOffs(230, 0).addBox(0.000F, 1.400F, -3.200F, 3.900F, 4.400F, 6.400F),
                PartPose.offsetAndRotation(0.800F, -3.200F, 0.000F, 0.000F, 0.000F, -0.175F));
        root.getChild("left_arm").addOrReplaceChild("c22", CubeListBuilder.create().texOffs(87, 26).addBox(0.000F, 5.600F, -3.100F, 4.200F, 1.800F, 6.200F),
                PartPose.offsetAndRotation(0.800F, -3.200F, 0.000F, 0.000F, 0.000F, -0.175F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition leggings() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        root.getChild("body").addOrReplaceChild("c0", CubeListBuilder.create().texOffs(32, 26).addBox(-4.800F, 8.800F, -3.000F, 9.600F, 2.200F, 6.000F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c1", CubeListBuilder.create().texOffs(90, 36).addBox(-4.500F, 11.000F, -2.600F, 9.000F, 1.200F, 5.200F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c2", CubeListBuilder.create().texOffs(228, 36).addBox(-1.100F, 8.600F, -4.100F, 2.200F, 2.400F, 1.100F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c3", CubeListBuilder.create().texOffs(210, 44).addBox(0.000F, -0.500F, -3.800F, 2.300F, 1.100F, 0.700F),
                PartPose.offsetAndRotation(0.900F, 9.600F, 0.000F, 0.000F, 0.000F, 0.279F));
        root.getChild("body").addOrReplaceChild("c4", CubeListBuilder.create().texOffs(217, 44).addBox(-2.300F, -0.500F, -3.800F, 2.300F, 1.100F, 0.700F),
                PartPose.offsetAndRotation(-0.900F, 9.600F, 0.000F, 0.000F, 0.000F, -0.279F));
        root.getChild("body").addOrReplaceChild("c5", CubeListBuilder.create().texOffs(166, 36).addBox(-0.400F, 0.000F, -4.200F, 0.900F, 4.200F, 0.600F),
                PartPose.offsetAndRotation(0.600F, 10.800F, 0.000F, 0.000F, 0.000F, -0.070F));
        root.getChild("body").addOrReplaceChild("c6", CubeListBuilder.create().texOffs(171, 36).addBox(-0.500F, 0.000F, -4.200F, 0.900F, 4.200F, 0.600F),
                PartPose.offsetAndRotation(-0.600F, 10.800F, 0.000F, 0.000F, 0.000F, 0.070F));
        root.getChild("body").addOrReplaceChild("c7", CubeListBuilder.create().texOffs(101, 44).addBox(0.300F, 14.800F, -4.400F, 1.500F, 2.200F, 1.000F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("body").addOrReplaceChild("c8", CubeListBuilder.create().texOffs(108, 44).addBox(-1.800F, 14.800F, -4.400F, 1.500F, 2.200F, 1.000F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("right_leg").addOrReplaceChild("c9", CubeListBuilder.create().texOffs(111, 0).addBox(-2.350F, -0.400F, -2.350F, 4.300F, 6.800F, 4.700F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("right_leg").addOrReplaceChild("c10", CubeListBuilder.create().texOffs(176, 36).addBox(-3.000F, 0.000F, -0.400F, 4.400F, 3.900F, 0.800F),
                PartPose.offsetAndRotation(0.000F, -0.500F, -2.800F, -0.070F, 0.000F, 0.000F));
        root.getChild("right_leg").addOrReplaceChild("c11", CubeListBuilder.create().texOffs(115, 44).addBox(-3.200F, 0.000F, -0.400F, 4.700F, 2.400F, 0.800F),
                PartPose.offsetAndRotation(0.000F, 3.200F, -3.000F, -0.105F, 0.000F, 0.000F));
        root.getChild("right_leg").addOrReplaceChild("c12", CubeListBuilder.create().texOffs(22, 36).addBox(-3.000F, 0.000F, -0.400F, 4.500F, 5.900F, 0.700F),
                PartPose.offsetAndRotation(0.000F, -0.500F, 2.800F, 0.087F, 0.000F, 0.000F));
        root.getChild("right_leg").addOrReplaceChild("c13", CubeListBuilder.create().texOffs(180, 0).addBox(-0.600F, 0.000F, -2.600F, 0.900F, 5.900F, 5.200F),
                PartPose.offsetAndRotation(-2.600F, -0.500F, 0.000F, 0.000F, 0.000F, 0.105F));
        root.getChild("left_leg").addOrReplaceChild("c14", CubeListBuilder.create().texOffs(130, 0).addBox(-1.950F, -0.400F, -2.350F, 4.300F, 6.800F, 4.700F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("left_leg").addOrReplaceChild("c15", CubeListBuilder.create().texOffs(188, 36).addBox(-1.400F, 0.000F, -0.400F, 4.400F, 3.900F, 0.800F),
                PartPose.offsetAndRotation(0.000F, -0.500F, -2.800F, -0.070F, 0.000F, 0.000F));
        root.getChild("left_leg").addOrReplaceChild("c16", CubeListBuilder.create().texOffs(127, 44).addBox(-1.500F, 0.000F, -0.400F, 4.700F, 2.400F, 0.800F),
                PartPose.offsetAndRotation(0.000F, 3.200F, -3.000F, -0.105F, 0.000F, 0.000F));
        root.getChild("left_leg").addOrReplaceChild("c17", CubeListBuilder.create().texOffs(34, 36).addBox(-1.500F, 0.000F, -0.400F, 4.500F, 5.900F, 0.700F),
                PartPose.offsetAndRotation(0.000F, -0.500F, 2.800F, 0.087F, 0.000F, 0.000F));
        root.getChild("left_leg").addOrReplaceChild("c18", CubeListBuilder.create().texOffs(194, 0).addBox(-0.300F, 0.000F, -2.600F, 0.900F, 5.900F, 5.200F),
                PartPose.offsetAndRotation(2.600F, -0.500F, 0.000F, 0.000F, 0.000F, -0.105F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition boots() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        root.getChild("right_leg").addOrReplaceChild("c0", CubeListBuilder.create().texOffs(114, 14).addBox(-2.300F, 6.000F, -2.600F, 4.600F, 4.600F, 5.200F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("right_leg").addOrReplaceChild("c1", CubeListBuilder.create().texOffs(46, 36).addBox(-2.450F, 5.800F, -2.750F, 4.900F, 1.000F, 5.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("right_leg").addOrReplaceChild("c2", CubeListBuilder.create().texOffs(185, 14).addBox(-2.400F, 10.200F, -3.800F, 4.800F, 2.100F, 6.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("left_leg").addOrReplaceChild("c3", CubeListBuilder.create().texOffs(135, 14).addBox(-2.300F, 6.000F, -2.600F, 4.600F, 4.600F, 5.200F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("left_leg").addOrReplaceChild("c4", CubeListBuilder.create().texOffs(68, 36).addBox(-2.450F, 5.800F, -2.750F, 4.900F, 1.000F, 5.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        root.getChild("left_leg").addOrReplaceChild("c5", CubeListBuilder.create().texOffs(209, 14).addBox(-2.400F, 10.200F, -3.800F, 4.800F, 2.100F, 6.500F),
                PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.000F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
