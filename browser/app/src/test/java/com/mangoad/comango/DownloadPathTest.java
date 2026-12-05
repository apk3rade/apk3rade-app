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

    @Test public void updateCheckRunsOnceAWeek() {
        long day = 24L * 3600 * 1000, now = 1_800_000_000_000L;
        assertTrue("never checked before", DownloaderActivity.shouldCheckForUpdate(0, now));
        assertFalse("checked a day ago", DownloaderActivity.shouldCheckForUpdate(now - day, now));
        assertFalse("checked six days ago", DownloaderActivity.shouldCheckForUpdate(now - 6 * day, now));
        assertTrue("checked eight days ago", DownloaderActivity.shouldCheckForUpdate(now - 8 * day, now));
    }

    @Test public void unsafeNamesAreMadeSafe() {
        assertEquals("passwd", Dl.clean("../etc/passwd"));
        assertEquals("abc.pdf", Dl.clean("a:b*c?.pdf"));
        assertEquals("hidden", Dl.clean("  .hidden  "));
        assertEquals("", Dl.clean(null));
        assertEquals("ملف.pdf", Dl.clean("ملف.pdf"));
        String longName = Dl.clean("x".repeat(400) + ".pdf");
        assertTrue("length " + longName.length(), longName.length() <= Dl.MAX_NAME);
        assertTrue(longName.endsWith(".pdf"));
    }

    @Test public void aNameWithNoExtensionTakesOneFromTheType() {
        assertEquals("file.pdf", Dl.withExtension("file", "application/pdf"));
        assertEquals("file.pdf", Dl.withExtension("file", "application/pdf; charset=binary"));
        assertEquals("file.PDF", Dl.withExtension("file.PDF", "application/pdf"));
        assertEquals("file", Dl.withExtension("file", "application/octet-stream"));
        assertEquals("file", Dl.withExtension("file", null));
        assertEquals("download.zip", Dl.withExtension("", "application/zip"));
    }

    @Test public void aRememberedNameIsAvoidedEvenWhenTheFileIsInvisible() {
        // Android 11+ hides another app's file in Downloads from File.exists(), so the remembered name is the guard
        java.util.Set<String> taken = new java.util.HashSet<>(java.util.Arrays.asList("report.pdf"));
        assertEquals("report-1.pdf", Dl.unique("", "report.pdf", taken, pub()));
        MainActivity a = open();
        a.store.sp.edit().putString("dlused", "12 report.pdf\n11 other.pdf").commit();
        assertEquals("report-1.pdf", a.downloadPath("report.pdf"));
        assertTrue(a.dlTaken().contains("other.pdf"));
    }

    @Test public void rememberedNamesAreCappedAndNewestFirst() {
        MainActivity a = open();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 60; i++) b.append(100 + i).append("\tf").append(i).append(".pdf\t\n");
        a.store.sp.edit().putString("dlused", b.toString()).commit();
        a.rememberDownload(999, "new.pdf", "https://example.com/new.pdf");
        java.util.List<Dls.Rec> recs = Dls.parse(a.store.sp.getString("dlused", ""));
        assertEquals(40, recs.size());
        assertEquals(999, recs.get(0).id);
        assertEquals("new.pdf", recs.get(0).name);
        assertEquals("https://example.com/new.pdf", recs.get(0).url);
        assertTrue(a.dlTaken().contains("new.pdf"));
        a.forgetDownload(999);
        assertFalse(a.dlTaken().contains("new.pdf"));
    }

    @Test public void oldRecordsWithoutAUrlStillRead() {
        java.util.List<Dls.Rec> recs = Dls.parse("12 report.pdf\n13\nnot a record\n14\tclip.mp4\thttps://x/clip.mp4");
        assertEquals(2, recs.size());
        assertEquals(12, recs.get(0).id);
        assertEquals("report.pdf", recs.get(0).name);
        assertEquals("", recs.get(0).url);
        assertEquals(14, recs.get(1).id);
        assertEquals("https://x/clip.mp4", recs.get(1).url);
    }

    @Test public void aRecordCannotBreakTheLineFormat() {
        String line = Dls.line(7, "a\tb\nc.mp4", "https://x/y");
        assertEquals(1, line.split("\n").length);
        assertEquals("a b c.mp4", Dls.parse(line).get(0).name);
    }

    @Test public void everyDownloadStateReadsHonestly() {
        assertEquals("تم التحميل", Dls.status(android.app.DownloadManager.STATUS_SUCCESSFUL, 10, 10, 0));
        assertTrue(Dls.status(android.app.DownloadManager.STATUS_FAILED, 0, 0, 404).contains("404"));
        assertTrue(Dls.status(android.app.DownloadManager.STATUS_FAILED, 0, 0, 198).contains("المساحة"));
        assertEquals("مستني واي فاي", Dls.status(android.app.DownloadManager.STATUS_PAUSED, 0, 0, android.app.DownloadManager.PAUSED_QUEUED_FOR_WIFI));
        assertEquals("مستني شبكة", Dls.status(android.app.DownloadManager.STATUS_PAUSED, 0, 0, android.app.DownloadManager.PAUSED_WAITING_FOR_NETWORK));
        assertEquals("بينزل 42%", Dls.status(android.app.DownloadManager.STATUS_RUNNING, 42, 100, 0));
        assertEquals("بينزل", Dls.status(android.app.DownloadManager.STATUS_RUNNING, 0, -1, 0));
    }

    @Test public void theStoragePermissionIsAskedForOnlyWhereItIsNeeded() {
        assertTrue(Dl.needsStoragePermission(24, false));
        assertTrue(Dl.needsStoragePermission(28, false));
        assertFalse("already granted", Dl.needsStoragePermission(28, true));
        assertFalse("Android 10+ needs nothing", Dl.needsStoragePermission(29, false));
        assertFalse(Dl.needsStoragePermission(34, false));
    }

    @Test public void wifiOnlySaysItIsWaiting() {
        assertTrue(Dl.waitsForWifi(true, false));
        assertFalse(Dl.waitsForWifi(true, true));
        assertFalse(Dl.waitsForWifi(false, false));
    }

    @Test public void failureReasonsAreReadable() {
        assertTrue(MainActivity.whyText(488).contains("موجود"));
        assertTrue(MainActivity.whyText(198).contains("المساحة"));
        assertTrue(MainActivity.whyText(404).contains("404"));
        assertTrue(MainActivity.whyText(503).contains("السيرفر"));
    }
}
