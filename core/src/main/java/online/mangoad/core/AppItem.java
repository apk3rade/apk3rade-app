package online.mangoad.core;

import org.json.*;
import java.util.*;

public final class AppItem {
  public String id = "", slug = "", name = "", pkg = "", version = "", size = "", cat = "", icon = "", desc = "", apk = "", dev = "", updated = "";
  public String downloads = "", rating = "", ratingCount = "", shortDesc = "", pageUrl = "", dlPage = "", devUrl = "", sha = "", minAndroid = "", changelog = "", created = "", sizeMb = "";
  public boolean isNew;
  public boolean premium; // member-only edition
  public String minTier = "", tierNote = "";
  // update by patch: what the store offers for this version, and its global switch
  public String patchUrl = "", patchSha = "", patchFromSha = "", patchToSha = "";
  public long patchSize = 0, patchFullSize = 0;
  public int deltasEnabled = -1; // -1 not stated, 0 off, 1 on
  public List<String> shots = new ArrayList<>();
  public List<String[]> versions = new ArrayList<>(); // version, date, notes

  public static AppItem from(JSONObject o) {
    AppItem a = new AppItem();
    a.id = s(o, "id"); a.pkg = s(o, "package"); a.slug = s(o, "slug"); if (a.slug.isEmpty()) a.slug = a.pkg; if (a.pkg.isEmpty()) a.pkg = a.slug;
    a.name = s(o, "name"); a.version = s(o, "version"); if (a.version.isEmpty()) a.version = s(o, "latest_version");
    a.size = s(o, "size"); a.cat = s(o, "category"); a.icon = s(o, "icon_url");
    a.shortDesc = s(o, "short_desc"); a.desc = s(o, "description"); if (a.desc.isEmpty()) a.desc = a.shortDesc;
    a.apk = s(o, "direct_apk_url"); if (a.apk.isEmpty()) a.apk = s(o, "apk_url"); a.dlPage = s(o, "download_url"); a.pageUrl = s(o, "url");
    JSONObject d = o.optJSONObject("developer"); a.dev = d != null ? s(d, "name") : s(o, "developer"); if (d != null) a.devUrl = s(d, "url");
    a.updated = s(o, "updated_at"); a.downloads = s(o, "downloads"); a.rating = s(o, "rating"); a.ratingCount = s(o, "rating_count");
    a.sizeMb = s(o, "size_mb"); a.isNew = o.optBoolean("is_new", false); a.created = s(o, "created_at"); a.sha = s(o, "sha256"); a.minAndroid = s(o, "min_android"); a.changelog = s(o, "changelog");
    a.premium = o.optBoolean("premium_enabled", false) || o.optBoolean("is_premium", false) || o.optBoolean("premium", false) || o.optBoolean("members_only", false);
    a.minTier = s(o, "min_tier"); if (a.minTier.isEmpty()) a.minTier = s(o, "tier");
    if (o.has("deltas_enabled") && !o.isNull("deltas_enabled")) a.deltasEnabled = o.optBoolean("deltas_enabled", true) ? 1 : 0;
    JSONObject dl = o.optJSONObject("delta");
    if (dl != null) {
      a.patchUrl = s(dl, "patch_url"); a.patchSha = s(dl, "patch_sha256");
      a.patchFromSha = s(dl, "from_sha256"); a.patchToSha = s(dl, "to_sha256");
      a.patchSize = dl.optLong("patch_size", 0); a.patchFullSize = dl.optLong("full_size", 0);
      if (a.patchFullSize <= 0) a.patchFullSize = dl.optLong("to_size", 0);
    }
    a.tierNote = s(o, "premium_note");
    JSONArray sh = o.optJSONArray("screenshots");
    if (sh != null) for (int i = 0; i < sh.length(); i++) a.shots.add(sh.optString(i));
    JSONArray vs = o.optJSONArray("versions");
    if (vs != null) for (int i = 0; i < vs.length(); i++) { JSONObject v = vs.optJSONObject(i); if (v != null) a.versions.add(new String[]{s(v, "version"), s(v, "date").isEmpty() ? s(v, "created_at") : s(v, "date"), s(v, "notes").isEmpty() ? s(v, "changelog") : s(v, "notes")}); }
    return a;
  }
  public JSONObject toJson() { try { return new JSONObject().put("id", id).put("slug", slug).put("name", name).put("package", pkg).put("version", version).put("size", size).put("category", cat).put("icon_url", icon).put("apk_url", apk).put("developer", dev); } catch (JSONException e) { return new JSONObject(); } }
  public static String s(JSONObject o, String k) { return o.isNull(k) ? "" : o.optString(k, ""); }
  public static List<AppItem> list(String json) throws JSONException {
    JSONObject r = new JSONObject(json);
    JSONArray arr = r.optJSONArray("apps"); if (arr == null) arr = r.optJSONArray("updates");
    List<AppItem> out = new ArrayList<>();
    if (arr != null) for (int i = 0; i < arr.length(); i++) out.add(from(arr.getJSONObject(i)));
    return out;
  }
}
