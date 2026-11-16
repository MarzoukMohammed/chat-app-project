package chatApp;

import java.util.prefs.Preferences;

public class PrefsRemover {
    private static final Preferences prefs = Preferences.userNodeForPackage(ChatController.class);
    static void main() {

        try {
            prefs.remove("username");
            prefs.flush();
        } catch (Exception e ){
            System.out.println(e.getMessage());
        }
    }
}
