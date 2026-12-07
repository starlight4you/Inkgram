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
 * Inkgram: reader for generated AI novels.
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.AiNovelStorage;
import org.thunderdog.challegram.widget.NovelReaderView;

import me.vkryl.android.widget.FrameLayoutFix;

public class AiNovelController extends ViewController<AiNovelController.Args> {
  public static class Args {
    public final AiNovelStorage.Novel novel;

    public Args (@NonNull AiNovelStorage.Novel novel) {
      this.novel = novel;
    }
  }

  private NovelReaderView readerView;

  public AiNovelController (Context context, Tdlib tdlib, @NonNull AiNovelStorage.Novel novel) {
    super(context, tdlib);
    setArguments(new Args(novel));
  }

  @Override
  public int getId () {
    return R.id.controller_aiNovel;
  }

  @Override
  public CharSequence getName () {
    return getArgumentsStrict().novel.title;
  }

  @Override
  public boolean passNameToHeader () {
    return true;
  }

  @Override
  protected View onCreateView (Context context) {
    FrameLayoutFix contentView = new FrameLayoutFix(context);
    ViewSupport.setThemedBackground(contentView, ColorId.filling, this);
    contentView.setLayoutParams(FrameLayoutFix.newParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
    ));

    readerView = new NovelReaderView(context);
    int side = Screen.dp(28f);
    readerView.setPadding(side, HeaderView.getSize(true) + Screen.dp(22f), side, Screen.dp(52f));
    readerView.setFontSize(Settings.instance().getAiNovelReaderFontSize());
    readerView.setText(getArgumentsStrict().novel.body);
    readerView.setLayoutParams(FrameLayoutFix.newParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
    ));
    contentView.addView(readerView);
    addThemeInvalidateListener(readerView);
    return contentView;
  }

  @Override
  public boolean onKeyDown (int keyCode, KeyEvent event) {
    if (readerView != null) {
      if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
        readerView.nextPage();
        return true;
      }
      if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
        readerView.previousPage();
        return true;
      }
    }
    return super.onKeyDown(keyCode, event);
  }

  @Override
  public boolean onKeyUp (int keyCode, KeyEvent event) {
    if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
      return true;
    }
    return super.onKeyUp(keyCode, event);
  }
}
