package mod.cdv.tnpc.data;

public class TemplateException extends RuntimeException {
    public TemplateException(String message) {
        super(message + " |: Easy Fix: Check or delete your tacz_npcs config!");
    }
}
