package cat.narezany.margyt;

import android.content.Context;
import android.view.View;

import java.io.File;

public interface SeasonGame {
    View open(Context context, File folder, SeasonHost host);
    void resume();
    void pause();
    void release();
    void back();
    boolean key(int code, boolean down, int repeat);
}
