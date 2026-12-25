package com.michaelsebero.manytweaks.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public class ManyTweaksTransformer implements IClassTransformer {

    private static final Logger LOG = LogManager.getLogger("ManyTweaks");
    private static final String HOOKS = "com/michaelsebero/manytweaks/client/ClientHooks";
    private static final String LOAF_POSE = "com/michaelsebero/manytweaks/client/LoafPose";
    private static final String SLIME_COLORS = "com/michaelsebero/manytweaks/slimes/SlimeColors";
    private static final String BABY_HOOKS = "com/michaelsebero/manytweaks/babies/BabyHooks";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        switch (transformedName) {
            case "net.minecraft.tileentity.TileEntity":
                return patch(transformedName, bytes, ManyTweaksTransformer::patchRenderDistance);
            case "net.minecraft.client.renderer.EntityRenderer":
                return patch(transformedName, bytes, ManyTweaksTransformer::patchTerrainSetup);
            case "net.minecraft.client.renderer.entity.RenderLivingBase":
                return patch(transformedName, bytes, ManyTweaksTransformer::patchLivingRenderer);
            case "net.minecraft.client.renderer.entity.RenderManager":
                return patch(transformedName, bytes, ManyTweaksTransformer::patchEntityDrawing);
            case "net.minecraft.client.renderer.entity.Render":
                return patch(transformedName, bytes, method -> patchBabyChecks(method) | patchEntityTexture(method));
            case "net.minecraft.client.renderer.entity.layers.LayerMooshroomMushroom":
                return patch(transformedName, bytes, ManyTweaksTransformer::patchBabyChecks);
            case "net.minecraft.entity.EntityAgeable":
                return patch(transformedName, bytes, ManyTweaksTransformer::patchAgeable);
            case "net.minecraft.entity.monster.EntitySlime":
                return patch(transformedName, bytes, ManyTweaksTransformer::patchSlimeSplitting);
            case "net.minecraft.entity.monster.EntityZombie":
                return patch(transformedName, bytes, method -> isNamed(method.name, "isChild", "func_70631_g_")
                        && patchReturns(method, Opcodes.IRETURN, BABY_HOOKS, "isChild", "(ZLnet/minecraft/entity/Entity;)Z"));
            default:
                return bytes;
        }
    }

    private interface Patch {
        boolean apply(MethodNode method);
    }

    private static byte[] patch(String className, byte[] bytes, Patch patch) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            patched |= patch.apply(method);
        }
        if (!patched) {
            // Expected for TileEntity on a dedicated server, where the method is stripped.
            LOG.debug("Nothing to patch in {}", className);
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        LOG.info("Patched {}", className);
        return writer.toByteArray();
    }

    private static boolean patchRenderDistance(MethodNode method) {
        if (!method.desc.equals("()D") || !isNamed(method.name, "getMaxRenderDistanceSquared", "func_145833_n")) {
            return false;
        }
        return patchReturns(method, Opcodes.DRETURN, HOOKS, "maxRenderDistanceSquared", "(DLnet/minecraft/tileentity/TileEntity;)D");
    }

    /** Passes what an instance method returns, along with the instance, through a hook. */
    private static boolean patchReturns(MethodNode method, int returnOpcode, String owner, String hook, String desc) {
        boolean patched = false;
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn.getOpcode() == returnOpcode) {
                method.instructions.insertBefore(insn, new VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, owner, hook, desc, false));
                patched = true;
            }
        }
        return patched;
    }

    /** The last argument of setupTerrain is whether the player is a spectator. */
    private static boolean patchTerrainSetup(MethodNode method) {
        boolean patched = false;
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (isNamed(call.name, "setupTerrain", "func_174970_a") && call.desc.endsWith("IZ)V")) {
                    method.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS,
                            "seesThroughBlocks", "(Z)Z", false));
                    patched = true;
                }
            }
        }
        return patched;
    }

    private static boolean patchLivingRenderer(MethodNode method) {
        boolean patched = patchBabyChecks(method);
        if (isNamed(method.name, "doRender", "func_76986_a")) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof MethodInsnNode
                        && isNamed(((MethodInsnNode) insn).name, "setLivingAnimations", "func_78086_a")) {
                    method.instructions.insert(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, LOAF_POSE, "apply",
                            "(Lnet/minecraft/client/renderer/entity/RenderLivingBase;Lnet/minecraft/entity/EntityLivingBase;)V", false));
                    method.instructions.insert(insn, new VarInsnNode(Opcodes.ALOAD, 1));
                    method.instructions.insert(insn, new VarInsnNode(Opcodes.ALOAD, 0));
                    patched = true;
                }
            }
        }
        if (isNamed(method.name, "prepareScale", "func_188322_c")) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof MethodInsnNode
                        && isNamed(((MethodInsnNode) insn).name, "preRenderCallback", "func_77041_b")) {
                    method.instructions.insert(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS,
                            "scaleBaby", "(Lnet/minecraft/entity/EntityLivingBase;)V", false));
                    method.instructions.insert(insn, new VarInsnNode(Opcodes.ALOAD, 1));
                    patched = true;
                }
            }
        }
        return patched;
    }

    /** Keeps the original call, so that other mods still find it. */
    private static boolean patchEntityDrawing(MethodNode method) {
        if (!isNamed(method.name, "renderEntity", "func_188391_a")) {
            return false;
        }
        boolean patched = false;
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn instanceof MethodInsnNode && isNamed(((MethodInsnNode) insn).name, "doRender", "func_76986_a")) {
                InsnList before = new InsnList();
                before.add(new VarInsnNode(Opcodes.ALOAD, 0));
                before.add(new VarInsnNode(Opcodes.ALOAD, 1));
                before.add(new VarInsnNode(Opcodes.DLOAD, 2));
                before.add(new VarInsnNode(Opcodes.DLOAD, 4));
                before.add(new VarInsnNode(Opcodes.DLOAD, 6));
                before.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "beforeDrawing",
                        "(Lnet/minecraft/client/renderer/entity/RenderManager;Lnet/minecraft/entity/Entity;DDD)V", false));
                method.instructions.insertBefore(insn, before);
                method.instructions.insert(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "afterDrawing", "()V", false));
                patched = true;
            }
        }
        return patched;
    }

    /**
     * The faster steps, the smaller shadow and the missing mushrooms of a baby stay. The number that follows a check, if
     * any, is what the baby's steps or shadow are multiplied by. The model's own isChild field is left alone.
     */
    private static boolean patchBabyChecks(MethodNode method) {
        boolean patched = false;
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof MethodInsnNode) || !((MethodInsnNode) insn).desc.equals("()Z")
                    || !isNamed(((MethodInsnNode) insn).name, "isChild", "func_70631_g_")
                    || insn.getNext().getOpcode() == Opcodes.PUTFIELD || insn.getPrevious().getOpcode() != Opcodes.ALOAD) {
                continue;
            }
            int entity = ((VarInsnNode) insn.getPrevious()).var;
            AbstractInsnNode jump = insn.getNext();
            insertAfter(method, insn, entity, "isBaby", "(ZLnet/minecraft/entity/Entity;)Z");
            for (AbstractInsnNode next = jump; next != null && !(next instanceof MethodInsnNode); next = next.getNext()) {
                if (next instanceof LdcInsnNode && ((LdcInsnNode) next).cst instanceof Float) {
                    insertAfter(method, next, entity, "grown", "(FLnet/minecraft/entity/Entity;)F");
                    break;
                }
            }
            patched = true;
        }
        return patched;
    }

    private static boolean patchEntityTexture(MethodNode method) {
        boolean patched = false;
        if (isNamed(method.name, "bindEntityTexture", "func_180548_c")) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof MethodInsnNode && isNamed(((MethodInsnNode) insn).name, "getEntityTexture", "func_110775_a")) {
                    insertAfter(method, insn, 1, "entityTexture",
                            "(Lnet/minecraft/util/ResourceLocation;Lnet/minecraft/entity/Entity;)Lnet/minecraft/util/ResourceLocation;");
                    patched = true;
                }
            }
        }
        return patched;
    }

    private static boolean patchSlimeSplitting(MethodNode method) {
        boolean patched = false;
        if (isNamed(method.name, "setDead", "func_70106_y")) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof MethodInsnNode && isNamed(((MethodInsnNode) insn).name, "createInstance", "func_70802_j")) {
                    method.instructions.insert(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, SLIME_COLORS, "inherit",
                            "(Lnet/minecraft/entity/monster/EntitySlime;Lnet/minecraft/entity/monster/EntitySlime;)"
                                    + "Lnet/minecraft/entity/monster/EntitySlime;", false));
                    method.instructions.insert(insn, new VarInsnNode(Opcodes.ALOAD, 0));
                    patched = true;
                }
            }
        }
        return patched;
    }

    private static void insertAfter(MethodNode method, AbstractInsnNode insn, int entity, String hook, String desc) {
        method.instructions.insert(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hook, desc, false));
        method.instructions.insert(insn, new VarInsnNode(Opcodes.ALOAD, entity));
    }

    private static boolean patchAgeable(MethodNode method) {
        if (isNamed(method.name, "getGrowingAge", "func_70874_b")) {
            return patchReturns(method, Opcodes.IRETURN, BABY_HOOKS, "growingAge", "(ILnet/minecraft/entity/Entity;)I");
        }
        if (isNamed(method.name, "setScale", "func_98055_j")) {
            InsnList start = new InsnList();
            start.add(new VarInsnNode(Opcodes.FLOAD, 1));
            start.add(new VarInsnNode(Opcodes.ALOAD, 0));
            start.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BABY_HOOKS, "hitboxScale",
                    "(FLnet/minecraft/entity/EntityAgeable;)F", false));
            start.add(new VarInsnNode(Opcodes.FSTORE, 1));
            method.instructions.insert(start);
            return true;
        }
        return false;
    }

    private static boolean isNamed(String name, String mcp, String srg) {
        return name.equals(mcp) || name.equals(srg);
    }
}
