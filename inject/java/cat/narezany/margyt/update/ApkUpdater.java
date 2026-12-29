package cat.narezany.margyt.update;

import android.content.Context;
import cat.narezany.margyt.DownloadTasks;
import cat.narezany.margyt.Net;
import cat.narezany.margyt.UpdatePackage;
import java.io.File;
import java.io.FileInputStream;

public final class ApkUpdater {
    private ApkUpdater() {}

    public static boolean download(Context context, UpdateManifest release, File target,
                                   Net.Along progress, DownloadTasks.Control control) throws Exception {
        if (!release.hasApk()) return false;
        File candidate = new File(target.getParentFile(), "radontok-candidate.apk");
        try {
            if (!Net.download(release.url, candidate, progress, control)) return false;
            UpdateManager.checkHash(new FileInputStream(candidate), release.sha256);
            UpdatePackage.check(context, candidate);
            return !control.cancelled() && candidate.renameTo(target);
        } finally {
            candidate.delete();
        }
    }
}
