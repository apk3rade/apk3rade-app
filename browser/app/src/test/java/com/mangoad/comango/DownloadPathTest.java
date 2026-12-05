package com.mangoad.comango;

import android.os.Environment;
import java.io.File;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** The path a download is written to: folder setting respected, and a repeat download never collides. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DownloadPathTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    static File pub() { return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS); }

    static void touch(String rel) throws Exception {
        File f = new File(pub(), rel);
        f.getParentFile().mkdirs();
        assertTrue(f.createNewFile() || f.exists());
    }

    @Test public void plainNameGoesStraightIntoDownloads() {
        MainActivity a = open();
        assertEquals("report.pdf", a.downloadPath("report.pdf"));
    }

    @Test public void aSecondCopyOfTheSameFileGetsASuffix() throws Exception {
        MainActivity a = open();
        touch("report.pdf");
        assertEquals("report-1.pdf", a.downloadPath("report.pdf"));
        touch("report-1.pdf");
        assertEquals("report-2.pdf", a.downloadPath("report.pdf"));
    }

    @Test public void aFileWithoutAnExtensionStillGetsASuffix() throws Exception {
        MainActivity a = open();
        touch("downloadfile");
        assertEquals("downloadfile-1", a.downloadPath("downloadfile"));
    }

    @Test public void theFolderSettingIsUsedAndCleaned() throws Exception {
        MainActivity a = open();
        a.store.sp.edit().putString("dlfolder", "//Comango//").commit();
        assertEquals("Comango/report.pdf", a.downloadPath("report.pdf"));
        touch("Comango/report.pdf");
        assertEquals("Comango/report-1.pdf", a.downloadPath("report.pdf"));
        a.store.sp.edit().putString("dlfolder", "..").commit();
        assertEquals("report.pdf", a.downloadPath("report.pdf"));
    }

    @Test public void theProgressNotificationBuildsWithItsCancelAction() {
        android.app.Notification n = DownloadService.buildNotification(
            RuntimeEnvironment.getApplication(), "جاري التحميل 42%", 420, true);
        assertNotNull(n);
        assertNotNull("cancel action is attached", n.actions);
        assertEquals(1, n.actions.length);
        assertNotNull("cancel action has an icon", n.actions[0].getIcon());
        assertNotNull(DownloadService.buildNotification(RuntimeEnvironment.getApplication(), "تم", 0, false));
    }

    @Test public void failureReasonsAreReadable() {
        assertTrue(MainActivity.whyText(488).contains("موجود"));
        assertTrue(MainActivity.whyText(198).contains("المساحة"));
        assertTrue(MainActivity.whyText(404).contains("404"));
        assertTrue(MainActivity.whyText(503).contains("السيرفر"));
    }
}
