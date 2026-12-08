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
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;

import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.HeaderButton;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.AiNovelStorage;
import org.thunderdog.challegram.widget.NovelReaderView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;

import me.vkryl.android.widget.FrameLayoutFix;

public class AiNovelController extends ViewController<AiNovelController.Args> implements Menu {
  private static final Charset UTF_8 = Charset.forName("UTF-8");
  private static final String SHARE_DIRECTORY = "ai_novel_share";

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
  protected int getMenuId () {
    return R.id.menu_aiNovel;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_aiNovel) {
      HeaderButton button = header.addButton(
        menu,
        R.id.menu_btn_share,
        R.drawable.baseline_share_arrow_24,
        getHeaderIconColorId(),
        this,
        Screen.dp(52f)
      );
      button.setTag(Lang.getString(R.string.Share));
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_share) {
      shareNovel();
    }
  }

  private void shareNovel () {
    AiNovelStorage.Novel novel = getArgumentsStrict().novel;
    File directory = new File(context.getCacheDir(), SHARE_DIRECTORY);
    if (!directory.exists() && !directory.mkdirs()) {
      Log.e("Unable to create AI novel share directory: %s", directory.getAbsolutePath());
      UI.showToast(Lang.getString(R.string.AiNovelShareFailed), Toast.LENGTH_LONG);
      return;
    }
    File file = new File(directory, makeShareFileName(novel.title));
    try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), UTF_8)) {
      writer.write(novel.title);
      writer.write("\n\n");
      writer.write(novel.body);
      writer.write('\n');
    } catch (Throwable t) {
      Log.e("Unable to create AI novel text file", t);
      UI.showToast(Lang.getString(R.string.AiNovelShareFailed), Toast.LENGTH_LONG);
      return;
    }

    ShareController shareController = new ShareController(context, tdlib);
    shareController.setArguments(new ShareController.Args(file, "text/plain"));
    shareController.show();
  }

  private static String makeShareFileName (String title) {
    StringBuilder builder = new StringBuilder();
    if (title != null) {
      for (int i = 0; i < title.length() && builder.length() < 60; i++) {
        char c = title.charAt(i);
        if (c == '/' || c == '\\' || c == ':' || c == '*' || c == '?' || c == '"'
          || c == '<' || c == '>' || c == '|' || c == '\n' || c == '\r' || c == '\t') {
          c = '_';
        }
        builder.append(c);
      }
    }
    String name = builder.toString().trim();
    if (name.length() == 0) {
      name = "novel";
    }
    return name + ".txt";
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
    // The navigation layout already offsets content below the header.
    readerView.setPadding(side, Screen.dp(22f), side, Screen.dp(52f));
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
