package miyucomics.hexical.client;

import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class PalPoses {
    public static final int EVOCATION_PRIORITY = 200;
    public static final int HANDBELL_PRIORITY = 100;
    public static final int FLUTE_PRIORITY = 99;

    private PalPoses() {}

    public static final class EvocationLayer implements IAnimation {
        private final BooleanSupplier active;
        private final IntSupplier gameTicks;
        private float partialTick;
        private boolean firstPerson;

        public EvocationLayer(BooleanSupplier active, IntSupplier gameTicks) {
            this.active = active;
            this.gameTicks = gameTicks;
        }

        @Override
        public boolean isActive() {
            return active.getAsBoolean();
        }

        @Override
        public void setupAnim(AnimationData data) {
            partialTick = data.getPartialTick();
            firstPerson = data.isFirstPersonPass();
        }

        @Override
        public void get3DTransform(PlayerAnimBone bone) {
            if (firstPerson) return;
            float roll;
            switch (bone.name) {
                case "left_arm" -> roll = Mth.PI / 6f;
                case "right_arm" -> roll = -Mth.PI / 6f;
                default -> { return; }
            }
            float pitch = -Mth.PI * (1 + Mth.sin(gameTicks.getAsInt() + partialTick) / 6f);
            bone.rotation.set(pitch, 0, roll);
        }
    }

    public static final class FluteLayer implements IAnimation {
        private final Predicate<InteractionHand> holdsFlute;
        private final Supplier<HumanoidArm> dominantArm;
        private final IntSupplier gameTicks;
        private float partialTick;
        private boolean firstPerson;

        public FluteLayer(Predicate<InteractionHand> holdsFlute, Supplier<HumanoidArm> dominantArm, IntSupplier gameTicks) {
            this.holdsFlute = holdsFlute;
            this.dominantArm = dominantArm;
            this.gameTicks = gameTicks;
        }

        @Override
        public boolean isActive() {
            return holdsFlute.test(InteractionHand.MAIN_HAND) || holdsFlute.test(InteractionHand.OFF_HAND);
        }

        @Override
        public void setupAnim(AnimationData data) {
            partialTick = data.getPartialTick();
            firstPerson = data.isFirstPersonPass();
        }

        @Override
        public void get3DTransform(PlayerAnimBone bone) {
            if (firstPerson || !isActive()) return;
            var arm = holdsFlute.test(InteractionHand.MAIN_HAND) ? dominantArm.get() : dominantArm.get().getOpposite();
            boolean left = arm == HumanoidArm.LEFT;
            float mirror = left ? -1f : 1f;
            if (bone.name.equals(left ? "left_item" : "right_item")) {
                bone.position.set(2f * mirror, 5f, 8f);
                bone.rotation.set(60f * Mth.DEG_TO_RAD, 0f, -15f * mirror * Mth.DEG_TO_RAD);
                return;
            }
            boolean held = bone.name.equals(left ? "left_arm" : "right_arm");
            boolean assisting = bone.name.equals(left ? "right_arm" : "left_arm");
            if (!held && !assisting) return;

            float time = gameTicks.getAsInt() + partialTick;
            float pitch = (held ? 320f : 285f) + Mth.sin(time * 0.08f + 0.8f);
            float yaw = (held ? 0f : 60f) + Mth.sin(time * 0.06f + 0.2f);
            float roll = (held ? 100f : 10f) + Mth.sin(time * 0.07f);
            bone.rotation.set(pitch * Mth.DEG_TO_RAD, mirror * yaw * Mth.DEG_TO_RAD, mirror * roll * Mth.DEG_TO_RAD);
        }
    }

    public static final class HandbellLayer implements IAnimation {
        private static final int RING_TICKS = 10;
        private final Predicate<InteractionHand> holdsBell;
        private final Supplier<HumanoidArm> dominantArm;
        private final IntSupplier gameTicks;
        private InteractionHand ringingHand = InteractionHand.MAIN_HAND;
        private int remaining;
        private float partialTick;
        private boolean firstPerson;

        public HandbellLayer(Predicate<InteractionHand> holdsBell, Supplier<HumanoidArm> dominantArm, IntSupplier gameTicks) {
            this.holdsBell = holdsBell;
            this.dominantArm = dominantArm;
            this.gameTicks = gameTicks;
        }

        public boolean ring(InteractionHand hand) {
            if (!holdsBell.test(hand)) return false;
            ringingHand = hand;
            remaining = RING_TICKS;
            return true;
        }

        @Override
        public boolean isActive() {
            return holdsBell.test(InteractionHand.MAIN_HAND) || holdsBell.test(InteractionHand.OFF_HAND);
        }

        @Override
        public void tick(AnimationData data) {
            if (remaining > 0) remaining = holdsBell.test(ringingHand) ? remaining - 1 : 0;
        }

        @Override
        public void setupAnim(AnimationData data) {
            partialTick = data.getPartialTick();
            firstPerson = data.isFirstPersonPass();
        }

        @Override
        public FirstPersonMode getFirstPersonMode() {
            return ringing() ? FirstPersonMode.VANILLA : FirstPersonMode.NONE;
        }

        @Override
        public void get3DTransform(PlayerAnimBone bone) {
            InteractionHand heldHand = holdsBell.test(InteractionHand.MAIN_HAND)
                    ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            InteractionHand hand = ringing() ? ringingHand : heldHand;
            HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? dominantArm.get() : dominantArm.get().getOpposite();
            boolean left = arm == HumanoidArm.LEFT;
            float sign = left ? -1f : 1f;
            float wave = sign * ringRoll();
            if (firstPerson) {
                if (bone.name.equals(left ? "left_item" : "right_item")) bone.rotation.z += wave * Mth.DEG_TO_RAD;
                return;
            }
            if (!bone.name.equals(left ? "left_arm" : "right_arm")) return;

            float time = gameTicks.getAsInt() + partialTick;
            float pitch = Mth.sin(time * 0.08f + 0.8f) * 2f;
            float yaw = sign * Mth.sin(time * 0.06f + 0.2f) * 2f;
            float roll = sign * Mth.sin(time * 0.07f) * 2f + wave;
            bone.rotation.set((-90f + pitch) * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD, roll * Mth.DEG_TO_RAD);
        }

        private boolean ringing() {
            return remaining > 0 && holdsBell.test(ringingHand);
        }

        private float ringRoll() {
            if (!ringing()) return 0;
            float progress = (1f - remaining + partialTick) / RING_TICKS;
            float eased = (1f - Mth.cos(progress * Mth.PI)) / 2f;
            return Mth.sin(eased * Mth.TWO_PI) * 20f;
        }
    }
}
