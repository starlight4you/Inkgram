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
 * Inkgram: settings for AI novel generation.
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.Toast;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.AiNovelGenerator;
import org.thunderdog.challegram.util.AiNovelStorage;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.DoneButton;

import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;

public class AiNovelSettingsController extends RecyclerViewController<Void>
  implements View.OnClickListener {
  private SettingsAdapter adapter;
  private Call testCall;
  private boolean testing;
  private boolean testCanceled;
  private int testGeneration;

  public AiNovelSettingsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_aiNovelSettings;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.AiNovelSettings);
  }

  @Override
  public boolean passNameToHeader () {
    return true;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        final int itemId = item.getId();
        if (itemId == R.id.btn_aiNovelApiUrl) {
          view.setData(Settings.instance().getAiNovelApiUrl());
        } else if (itemId == R.id.btn_aiNovelApiKey) {
          view.setData(Settings.instance().isAiNovelConfigured()
            ? R.string.AiNovelConfigured
            : R.string.AiNovelNotSet);
        } else if (itemId == R.id.btn_aiNovelModel) {
          view.setData(Settings.instance().getAiNovelModel());
        } else if (itemId == R.id.btn_aiNovelFontSize) {
          view.setData(Lang.getString(
            R.string.AiNovelFontSizeValue,
            Settings.instance().getAiNovelReaderFontSize()
          ));
        }
      }
    };

    List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.AiNovel));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.AiNovelSettingsDescription));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(
      ListItem.TYPE_VALUED_SETTING_COMPACT,
      R.id.btn_aiNovelApiUrl,
      0,
      R.string.AiNovelApiUrl
    ));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(
      ListItem.TYPE_VALUED_SETTING_COMPACT,
      R.id.btn_aiNovelApiKey,
      0,
      R.string.AiNovelApiKey
    ));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(
      ListItem.TYPE_VALUED_SETTING_COMPACT,
      R.id.btn_aiNovelModel,
      0,
      R.string.AiNovelModel
    ));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_aiNovelTest, 0, R.string.AiNovelTest));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

    items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.AiNovelReading));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(
      ListItem.TYPE_VALUED_SETTING_COMPACT,
      R.id.btn_aiNovelFontSize,
      0,
      R.string.AiNovelReaderFontSize
    ));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_aiNovelClear, 0, R.string.AiNovelClear));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

    adapter.setItems(items, false);
    recyclerView.setAdapter(adapter);
  }

  @Override
  public void onClick (View v) {
    final int viewId = v.getId();
    if (viewId == R.id.btn_aiNovelApiUrl) {
      editValue(viewId);
    } else if (viewId == R.id.btn_aiNovelApiKey) {
      editValue(viewId);
    } else if (viewId == R.id.btn_aiNovelModel) {
      editValue(viewId);
    } else if (viewId == R.id.btn_aiNovelTest) {
      testConnection();
    } else if (viewId == R.id.btn_aiNovelFontSize) {
      showFontSizeOptions();
    } else if (viewId == R.id.btn_aiNovelClear) {
      showOptions(
        Lang.getString(R.string.AiNovelClearConfirm),
        new int[] {R.id.btn_delete, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.Delete), Lang.getString(R.string.Cancel)},
        (itemView, id) -> {
          if (id == R.id.btn_delete) {
            AiNovelStorage.clearAll();
            UI.showToast(Lang.getString(R.string.AiNovelCleared), Toast.LENGTH_SHORT);
          }
          return true;
        }
      );
    }
  }

  private void editValue (final int itemId) {
    EditTextController<String> controller = new EditTextController<>(context, tdlib);
    controller.setDelegate(new EditTextController.Delegate() {
      @Override
      public int getId () {
        return itemId;
      }

      @Override
      public CharSequence getName () {
        return Lang.getString(getLabelRes(itemId));
      }

      @Override
      public CharSequence getHint () {
        if (itemId == R.id.btn_aiNovelApiUrl) {
          return Lang.getString(R.string.AiNovelApiUrlHint);
        } else if (itemId == R.id.btn_aiNovelApiKey) {
          return Lang.getString(R.string.AiNovelApiKeyHint);
        } else {
          return Lang.getString(R.string.AiNovelModelHint);
        }
      }

      @Override
      public CharSequence getDescription () {
        if (itemId == R.id.btn_aiNovelApiUrl) {
          return Lang.getString(R.string.AiNovelApiUrlDescription);
        } else if (itemId == R.id.btn_aiNovelApiKey) {
          return Lang.getString(R.string.AiNovelApiKeyDescription);
        } else {
          return Lang.getString(R.string.AiNovelModelDescription);
        }
      }

      @Override
      public String getCurrentValue () {
        if (itemId == R.id.btn_aiNovelApiUrl) {
          return Settings.instance().getAiNovelApiUrl();
        } else if (itemId == R.id.btn_aiNovelApiKey) {
          return Settings.instance().getAiNovelApiKey();
        } else {
          return Settings.instance().getAiNovelModel();
        }
      }

      @Override
      public boolean onDonePressed (
        EditTextController<?> controller,
        DoneButton button,
        CharSequence value
      ) {
        String text = value != null ? value.toString().trim() : "";
        if (itemId == R.id.btn_aiNovelApiUrl) {
          Settings.instance().setAiNovelApiUrl(text);
        } else if (itemId == R.id.btn_aiNovelApiKey) {
          Settings.instance().setAiNovelApiKey(text);
        } else if (itemId == R.id.btn_aiNovelModel) {
          Settings.instance().setAiNovelModel(text);
        }
        adapter.updateValuedSettingById(itemId);
        controller.navigateBack();
        return true;
      }
    });
    navigateTo(controller);
  }

  private static int getLabelRes (int itemId) {
    if (itemId == R.id.btn_aiNovelApiUrl) {
      return R.string.AiNovelApiUrl;
    } else if (itemId == R.id.btn_aiNovelApiKey) {
      return R.string.AiNovelApiKey;
    } else {
      return R.string.AiNovelModel;
    }
  }

  private void showFontSizeOptions () {
    final int[] values = {16, 18, 20, 22, 24};
    final int[] ids = {
      R.id.btn_aiNovelFontSize16,
      R.id.btn_aiNovelFontSize18,
      R.id.btn_aiNovelFontSize20,
      R.id.btn_aiNovelFontSize22,
      R.id.btn_aiNovelFontSize24
    };
    String[] titles = new String[values.length];
    for (int i = 0; i < values.length; i++) {
      titles[i] = Lang.getString(R.string.AiNovelFontSizeValue, values[i]);
    }
    showOptions(
      Lang.boldify(Lang.getString(R.string.AiNovelReaderFontSize)),
      ids,
      titles,
      (itemView, id) -> {
        int value = 20;
        for (int i = 0; i < ids.length; i++) {
          if (ids[i] == id) {
            value = values[i];
            break;
          }
        }
        Settings.instance().setAiNovelReaderFontSize(value);
        adapter.updateValuedSettingById(R.id.btn_aiNovelFontSize);
        return true;
      }
    );
  }

  private void testConnection () {
    if (testing) {
      return;
    }
    if (!AiNovelGenerator.getConfig().isReady()) {
      UI.showToast(Lang.getString(R.string.AiNovelNotConfigured), Toast.LENGTH_LONG);
      return;
    }
    final int generation = ++testGeneration;
    testCanceled = false;
    testing = true;
    context.showProgress(Lang.getString(R.string.AiNovelTesting), () -> {
      testGeneration++;
      testCanceled = true;
      testing = false;
      if (testCall != null) {
        testCall.cancel();
        testCall = null;
      }
    });
    testCall = AiNovelGenerator.testConnection(
      AiNovelGenerator.getConfig(),
      new AiNovelGenerator.ResultCallback() {
        @Override
        public void onSuccess (String content) {
          runOnUiThreadOptional(() -> {
            if (testCanceled || generation != testGeneration) {
              return;
            }
            testCall = null;
            testing = false;
            context.hideProgress(false);
            UI.showToast(Lang.getString(R.string.AiNovelTestSuccess), Toast.LENGTH_SHORT);
          });
        }

        @Override
        public void onError (String message, Throwable cause) {
          runOnUiThreadOptional(() -> {
            if (testCanceled || generation != testGeneration) {
              return;
            }
            testCall = null;
            testing = false;
            context.hideProgress(false);
            UI.showToast(Lang.getString(R.string.AiNovelTestFailed, message), Toast.LENGTH_LONG);
          });
        }
      }
    );
  }

  @Override
  public void destroy () {
    testGeneration++;
    testCanceled = true;
    if (testing) {
      testing = false;
      context.hideProgress(false);
    }
    if (testCall != null) {
      testCall.cancel();
      testCall = null;
    }
    super.destroy();
  }
}
