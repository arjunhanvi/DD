package com.google.android.exoplayer2.text.webvtt;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DDTube: makes a cue's raw text safe for {@link WebvttCueParser}, so that every character the
 * captioner wrote is shown.
 *
 * <p>The text used to go through {@code Html.fromHtml} first. That joined the lines of a caption,
 * and it decoded {@code &amp;} and {@code &lt;} too early: the parser then took them for markup and
 * dropped what followed ("Q&A" became "Q", "I <3 you" became "I"). Here entities are decoded, and
 * only real formatting tags remain markup; every other {@code & < >} is escaped again.
 *
 * <p>Plain Java, so it is unit tested. Zero-width joiners matter in Indic scripts and are kept.
 */
public final class WebvttMarkup {

  /** Tags that style a caption, as VTT markup or, from some captioners, escaped HTML. */
  private static final Pattern TAG = Pattern.compile(
      "</?(?:b|i|u|c|v|s|lang|ruby|rt|font|span|div|p|strong|em)(?:[ .\\t][^<>]*)?/?>|<\\d[\\d:.]*>",
      Pattern.CASE_INSENSITIVE);
  private static final Pattern LINE_BREAK = Pattern.compile("<br ?/?>", Pattern.CASE_INSENSITIVE);
  private static final Pattern ENTITY = Pattern.compile("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|[a-zA-Z]{2,8});");
  private static final Map<String, String> NAMED = new HashMap<>();

  static {
    NAMED.put("amp", "&");
    NAMED.put("lt", "<");
    NAMED.put("gt", ">");
    NAMED.put("quot", "\"");
    NAMED.put("apos", "'");
    NAMED.put("nbsp", " ");
    NAMED.put("zwj", "\u200D");
    NAMED.put("zwnj", "\u200C");
    NAMED.put("lrm", "\u200E");
    NAMED.put("rlm", "\u200F");
    NAMED.put("hellip", "\u2026");
    NAMED.put("ndash", "\u2013");
    NAMED.put("mdash", "\u2014");
    NAMED.put("lsquo", "\u2018");
    NAMED.put("rsquo", "\u2019");
    NAMED.put("ldquo", "\u201C");
    NAMED.put("rdquo", "\u201D");
  }

  private WebvttMarkup() {}

  /** Returns the cue text as markup whose tags and entities the parser fully understands. */
  public static String normalize(String raw) {
    if (raw == null || (raw.indexOf('&') == -1 && raw.indexOf('<') == -1 && raw.indexOf('>') == -1)) {
      return raw;
    }
    StringBuilder out = new StringBuilder(raw.length() + 16);
    String text = LINE_BREAK.matcher(raw).replaceAll("\n");
    Matcher tag = TAG.matcher(text);
    int from = 0;
    while (tag.find()) {
      out.append(escape(decodeText(text.substring(from, tag.start()))));
      out.append(tag.group());
      from = tag.end();
    }
    return out.append(escape(decodeText(text.substring(from)))).toString();
  }

  /** Decodes entities, also those encoded twice, and drops formatting that arrived escaped. */
  private static String decodeText(String text) {
    if (text.indexOf('&') == -1) {
      return text;
    }
    String decoded = decodeEntities(decodeEntities(text));
    return TAG.matcher(LINE_BREAK.matcher(decoded).replaceAll("\n")).replaceAll("");
  }

  private static String decodeEntities(String text) {
    Matcher entity = ENTITY.matcher(text);
    StringBuilder out = null;
    int from = 0;
    while (entity.find()) {
      String value = valueOf(entity.group(1));
      if (value == null) {
        continue; // not an entity after all: it stays as written
      }
      if (out == null) {
        out = new StringBuilder(text.length());
      }
      out.append(text, from, entity.start()).append(value);
      from = entity.end();
    }
    return out == null ? text : out.append(text, from, text.length()).toString();
  }

  private static String valueOf(String entity) {
    if (entity.charAt(0) != '#') {
      return NAMED.get(entity);
    }
    boolean hex = entity.charAt(1) == 'x' || entity.charAt(1) == 'X';
    int code = Integer.parseInt(entity.substring(hex ? 2 : 1), hex ? 16 : 10);
    return code > 0 && Character.isValidCodePoint(code) ? new String(Character.toChars(code)) : null;
  }

  private static String escape(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
