package cat.narezany.margyt;

/** Ignore stale file-manager intents after upgrading from builds with the store. */
public final class PluginOpenActivity extends android.app.Activity {
    @Override protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        finish();
    }
}
