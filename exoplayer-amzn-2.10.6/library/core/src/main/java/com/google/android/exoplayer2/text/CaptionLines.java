package com.google.android.exoplayer2.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * DDTube: which lines are on screen for the captions active at one moment.
 *
 * <p>Automatic captions roll up: each cue repeats the line before it, and neighbouring cues
 * overlap in time. Only a whole line that one cue repeats from the end of the previous cue is
 * dropped. The words inside a line are never touched, and nothing is remembered from one
 * moment to the next, so a seek or a new track cannot damage a caption.
 *
 * <p>Plain Java, so it is unit tested.
 */
public final class CaptionLines {

  private CaptionLines() {}

  /**
   * @param cues The texts of the cues active now, in order.
   * @return The text to show, its lines separated by "\n". Empty if there is nothing to show.
   */
  public static String join(List<? extends CharSequence> cues) {
    List<String> lines = new ArrayList<>();
    for (CharSequence cue : cues) {
      List<String> next = split(cue);
      int repeated = Math.min(lines.size(), next.size());
      while (repeated > 0
          && !lines.subList(lines.size() - repeated, lines.size()).equals(next.subList(0, repeated))) {
        repeated--;
      }
      lines.addAll(next.subList(repeated, next.size()));
    }
    StringBuilder result = new StringBuilder();
    for (String line : lines) {
      result.append(result.length() == 0 ? "" : "\n").append(line);
    }
    return result.toString();
  }

  public static String join(CharSequence first, CharSequence second) {
    return join(Arrays.asList(first, second));
  }

  private static List<String> split(CharSequence cue) {
    if (cue == null) {
      return Collections.emptyList();
    }
    List<String> lines = new ArrayList<>();
    for (String line : cue.toString().split("[\\r\\n]+")) {
      String trimmed = line.trim().replaceAll(" {2,}", " ");
      if (!trimmed.isEmpty()) {
        lines.add(trimmed);
      }
    }
    return lines;
  }
}
