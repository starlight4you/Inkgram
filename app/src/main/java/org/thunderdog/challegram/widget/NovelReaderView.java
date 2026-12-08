/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 08/12/2026
 *
 * Inkgram: paginated, horizontally paged novel reader for e-ink.
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.AlignmentSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.AiNovelGenerator;
import org.thunderdog.challegram.util.EinkPageEffect;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple book-like page renderer: text is laid out once, split into pages by
 * line height, and drawn one page at a time. No scrolling or animated page
 * turning is used, which keeps e-ink refreshes predictable.
 */
public class NovelReaderView extends View {
  private static final Typeface SERIF = Typeface.create(Typeface.SERIF, Typeface.NORMAL);

  public interface PageChangeListener {
    void onPageChanged (int pageIndex, int pageCount);
  }

  private static final class Page {
    final int startLine;
    final int endLine;
    final int top;
    final int startOffset;

    Page (int startLine, int endLine, int top, int startOffset) {
      this.startLine = startLine;
      this.endLine = endLine;
      this.top = top;
      this.startOffset = startOffset;
    }
  }

  private final TextPaint textPaint;
  private final TextPaint footerPaint;
  private final List<Page> pages = new ArrayList<>();

  private String content;
  private StaticLayout layout;
  private int fontSizeSp = Settings.AI_NOVEL_DEFAULT_FONT_SIZE;
  private int pageHeight;
  private int currentPage;
  private float downX, downY;
  private long downTime;
  private @Nullable PageChangeListener listener;

  public NovelReaderView (Context context) {
    super(context);
    setClickable(true);
    setFocusable(true);
    setWillNotDraw(false);

    textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    textPaint.setTypeface(SERIF);
    footerPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    footerPaint.setTypeface(SERIF);
  }

  public void setPageChangeListener (@Nullable PageChangeListener listener) {
    this.listener = listener;
  }

  public void setFontSize (int fontSizeSp) {
    if (fontSizeSp < 12) {
      fontSizeSp = 12;
    } else if (fontSizeSp > 40) {
      fontSizeSp = 40;
    }
    if (this.fontSizeSp != fontSizeSp) {
      this.fontSizeSp = fontSizeSp;
      rebuildLayout();
    }
  }

  public void setText (@Nullable String text) {
    content = text;
    currentPage = 0;
    rebuildLayout();
  }

  public int getPageCount () {
    return pages.size();
  }

  public int getCurrentPage () {
    return currentPage;
  }

  public boolean nextPage () {
    if (currentPage + 1 < pages.size()) {
      setCurrentPage(currentPage + 1, EinkPageEffect.DIRECTION_LEFT);
      return true;
    }
    return false;
  }

  public boolean previousPage () {
    if (currentPage > 0) {
      setCurrentPage(currentPage - 1, EinkPageEffect.DIRECTION_RIGHT);
      return true;
    }
    return false;
  }

  private void setCurrentPage (int page, int direction) {
    currentPage = page;
    invalidate();
    if (Settings.instance().needPageFlipRipple()) {
      EinkPageEffect.onPageTurn(
        getContext(),
        direction,
        Settings.instance().getPageFlipRippleSpeedFlag()
      );
    }
    if (listener != null) {
      listener.onPageChanged(currentPage, pages.size());
    }
  }

  @Override
  protected void onSizeChanged (int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    rebuildLayout();
  }

  private void rebuildLayout () {
    int width = getWidth() - getPaddingLeft() - getPaddingRight();
    int height = getHeight() - getPaddingTop() - getPaddingBottom();
    if (width <= 0 || height <= 0 || content == null || content.length() == 0) {
      layout = null;
      pages.clear();
      currentPage = 0;
      invalidate();
      return;
    }
    // CJK fallback fonts can paint below StaticLayout's line box. Keep the
    // last line away from the clip boundary so its descenders are never cut.
    pageHeight = Math.max(1, height - Screen.dp(24f));

    int anchor = 0;
    if (!pages.isEmpty() && currentPage >= 0 && currentPage < pages.size()) {
      anchor = pages.get(currentPage).startOffset;
    }

    textPaint.setTextSize(Screen.sp(fontSizeSp));
    textPaint.setColor(Theme.getColor(ColorId.text));

    SpannableString spannable = new SpannableString(content);
    int lineStart = 0;
    while (lineStart < content.length()) {
      int lineEnd = content.indexOf('\n', lineStart);
      if (lineEnd == -1) {
        lineEnd = content.length();
      }
      String line = content.substring(lineStart, lineEnd).trim();
      if (AiNovelGenerator.isChapterHeading(line)) {
        spannable.setSpan(
          new StyleSpan(Typeface.BOLD),
          lineStart,
          lineEnd,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        spannable.setSpan(
          new RelativeSizeSpan(1.12f),
          lineStart,
          lineEnd,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        spannable.setSpan(
          new AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER),
          lineStart,
          lineEnd,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
      }
      lineStart = lineEnd + 1;
    }

    layout = new StaticLayout(
      spannable,
      textPaint,
      width,
      Layout.Alignment.ALIGN_NORMAL,
      1.55f,
      0f,
      false
    );

    pages.clear();
    int lineCount = layout.getLineCount();
    int pageStartLine = 0;
    int pageTop = layout.getLineTop(0);
    for (int line = 0; line < lineCount; line++) {
      int lineTop = layout.getLineTop(line);
      int lineBottom = layout.getLineBottom(line);
      if (line > pageStartLine) {
        String lineText = content.substring(
          layout.getLineStart(line),
          layout.getLineEnd(line)
        ).trim();
        if (AiNovelGenerator.isChapterHeading(lineText)) {
          pages.add(new Page(pageStartLine, line, pageTop, layout.getLineStart(pageStartLine)));
          pageStartLine = line;
          pageTop = lineTop;
          continue;
        }
      }
      if (lineBottom - pageTop > pageHeight && line > pageStartLine) {
        pages.add(new Page(pageStartLine, line, pageTop, layout.getLineStart(pageStartLine)));
        pageStartLine = line;
        pageTop = lineTop;
      }
    }
    if (lineCount > 0) {
      pages.add(new Page(pageStartLine, lineCount, pageTop, layout.getLineStart(pageStartLine)));
    }

    currentPage = 0;
    if (anchor > 0) {
      for (int i = 0; i < pages.size(); i++) {
        if (pages.get(i).startOffset <= anchor) {
          currentPage = i;
        } else {
          break;
        }
      }
    }
    if (currentPage >= pages.size()) {
      currentPage = Math.max(0, pages.size() - 1);
    }

    if (listener != null) {
      listener.onPageChanged(currentPage, pages.size());
    }
    invalidate();
  }

  @Override
  protected void onDraw (Canvas canvas) {
    super.onDraw(canvas);
    if (layout == null || pages.isEmpty() || currentPage < 0 || currentPage >= pages.size()) {
      return;
    }
    Page page = pages.get(currentPage);

    int left = getPaddingLeft();
    int top = getPaddingTop();
    int right = getWidth() - getPaddingRight();

    textPaint.setColor(Theme.getColor(ColorId.text));
    int save = canvas.save();
    // The page starts at the first line of the next page whose bottom did not
    // fit; its top can still be inside pageHeight. Clip at the bottom of the
    // last line of this page so that line cannot peek through.
    int pageBottom = top + pageHeight;
    if (page.endLine > page.startLine) {
      pageBottom = Math.min(
        pageBottom,
        top + layout.getLineBottom(page.endLine - 1) - page.top
      );
    }
    canvas.clipRect(left, top, right, pageBottom);
    canvas.translate(left, top - page.top);
    layout.draw(canvas);
    canvas.restoreToCount(save);

    footerPaint.setTextSize(Screen.sp(12f));
    footerPaint.setColor(Theme.getColor(ColorId.textLight));
    String footer = (currentPage + 1) + " / " + pages.size();
    float footerX = (getWidth() - footerPaint.measureText(footer)) / 2f;
    float footerY = getHeight() - Screen.dp(18f);
    canvas.drawText(footer, footerX, footerY, footerPaint);
  }

  @Override
  public boolean onTouchEvent (MotionEvent event) {
    switch (event.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        downX = event.getX();
        downY = event.getY();
        downTime = event.getEventTime();
        return true;
      case MotionEvent.ACTION_UP: {
        float dx = event.getX() - downX;
        float dy = event.getY() - downY;
        long duration = event.getEventTime() - downTime;
        if (Math.abs(dx) > Screen.dp(36f) && Math.abs(dx) > Math.abs(dy) * 1.5f) {
          if (dx < 0) {
            nextPage();
          } else {
            previousPage();
          }
        } else if (Math.abs(dx) < Screen.dp(12f)
          && Math.abs(dy) < Screen.dp(12f)
          && duration < 600L) {
          if (event.getX() < getWidth() * 0.3f) {
            previousPage();
          } else {
            nextPage();
          }
        }
        return true;
      }
      case MotionEvent.ACTION_CANCEL:
        return true;
      default:
        return true;
    }
  }

  @Override
  public boolean performClick () {
    super.performClick();
    return true;
  }
}
