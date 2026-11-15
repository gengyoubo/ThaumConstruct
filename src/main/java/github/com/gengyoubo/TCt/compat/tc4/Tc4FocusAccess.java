package github.com.gengyoubo.TCt.compat.tc4;

/** Shared contract. Arguments and the returned focus stack are MFCL legacy object handles. */
public interface Tc4FocusAccess {
    Object focusStack(Object wand);
    int color(Object focus);
    String ornament(Object focus);
    String depth(Object focus);
}
