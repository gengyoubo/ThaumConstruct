package github.com.gengyoubo.TCt.compat.tc4;

/** Host-side contract: the argument is an MFCL legacy stack handle, never a modern ItemStack. */
public interface Tc4WandAccess {
    boolean isStaff(Object stack);
    boolean isSceptre(Object stack);
    int getMaxVis(Object stack);
}
