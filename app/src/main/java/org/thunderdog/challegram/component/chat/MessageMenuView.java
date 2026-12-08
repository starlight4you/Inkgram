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
 * File created on 09/12/2026
 *
 * Inkgram: Telegram-Android-style message actions card with a quick reaction row.
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.TGReaction;
import org.thunderdog.challegram.navigation.OptionsLayout;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.MessageOptionsPagerController;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.widget.ReactionsSelectorRecyclerView;

import java.util.concurrent.TimeUnit;

import me.vkryl.android.widget.FrameLayoutFix;

public class MessageMenuView extends FrameLayoutFix {
  private static final int REACTION_BAR_HEIGHT_DP = 54;
  private static final int OPTION_HEIGHT_DP = 54;
  private static final int SCREEN_VERTICAL_RESERVE_DP = 160;

  private final MessagesController controller;
  private final TGMessage message;
  private final OptionDelegate delegate;
  private final Runnable dismiss;

  public MessageMenuView (
    Context context,
    MessagesController controller,
    ViewController.Options options,
    TGMessage message,
    OptionDelegate delegate,
    Runnable dismiss
  ) {
    super(context);
    this.controller = controller;
    this.message = message;
    this.delegate = delegate;
    this.dismiss = dismiss;

    setPadding(Screen.dp(1f), Screen.dp(1f), Screen.dp(1f), Screen.dp(1f));
    setBackground(createCardBackground());

    LinearLayout content = new LinearLayout(context);
    content.setOrientation(LinearLayout.VERTICAL);
    content.setLayoutParams(new FrameLayoutFix.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.WRAP_CONTENT
    ));
    addView(content);

    boolean reactionsVisible = false;
    if (message.canBeReacted()) {
      MessageOptionsPagerController.State reactionState =
        new MessageOptionsPagerController.State(message, options, this::onReactionClick);
      if (reactionState.availableReactions != null && reactionState.availableReactions.length > 0) {
        ReactionsSelectorRecyclerView selector =
          new ReactionsSelectorRecyclerView(context, reactionState);
        selector.setLayoutParams(new LinearLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          Screen.dp(REACTION_BAR_HEIGHT_DP)
        ));
        content.addView(selector);
        content.addView(createDivider());
        reactionsVisible = true;
      }
    }

    ScrollView actionsScroll = new ScrollView(context);
    actionsScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    actionsScroll.setVerticalScrollBarEnabled(false);
    actionsScroll.setFillViewport(false);

    LinearLayout actions = new LinearLayout(context);
    actions.setOrientation(LinearLayout.VERTICAL);
    actions.setLayoutParams(new ScrollView.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.WRAP_CONTENT
    ));

    int actionHeight = 0;
    int normalActionCount = 0;
    ViewController.OptionItem moreItem = null;
    for (int i = 0; i < options.items.length; i++) {
      ViewController.OptionItem item = options.items[i];
      if (item == ViewController.OptionItem.SEPARATOR) {
        actions.addView(createDivider());
        actionHeight += Screen.dp(1f);
        continue;
      }
      if (item.id == R.id.btn_messageMore) {
        moreItem = item;
        continue;
      }
      TextView row = OptionsLayout.genOptionView(
        context,
        item.id,
        item.name,
        item.textColor,
        item.icon,
        item.iconColor,
        this::onOptionClicked,
        null,
        null
      );
      row.setLayoutParams(new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        Screen.dp(OPTION_HEIGHT_DP)
      ));
      actions.addView(row);
      actionHeight += Screen.dp(OPTION_HEIGHT_DP);
      normalActionCount++;
      if (i + 1 < options.items.length
        && options.items[i + 1] != ViewController.OptionItem.SEPARATOR
        && options.items[i + 1].id != R.id.btn_messageMore) {
        actions.addView(createDivider());
        actionHeight += Screen.dp(1f);
      }
    }

    int reactionHeight = reactionsVisible ? Screen.dp(REACTION_BAR_HEIGHT_DP + 1) : 0;
    int maxRowsHeight = Screen.dp(OPTION_HEIGHT_DP * 4 + 4);
    int maxActionHeight = Math.max(
      Screen.dp(OPTION_HEIGHT_DP),
      Math.min(Screen.currentHeight() - Screen.dp(SCREEN_VERTICAL_RESERVE_DP) - reactionHeight, maxRowsHeight)
    );
    if (moreItem == null && normalActionCount > 4) {
      moreItem = new ViewController.OptionItem(
        R.id.btn_messageMore,
        Lang.getString(R.string.MoreMessageOptions),
        ViewController.OptionColor.NORMAL,
        R.drawable.baseline_more_horiz_24
      );
    }
    int visibleActionHeight = Math.min(actionHeight, maxActionHeight);
    actionsScroll.setLayoutParams(new LinearLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      Math.max(Screen.dp(OPTION_HEIGHT_DP), visibleActionHeight)
    ));
    actionsScroll.addView(actions);
    content.addView(actionsScroll);

    if (moreItem != null) {
      content.addView(createDivider());
      TextView moreRow = OptionsLayout.genOptionView(
        context,
        moreItem.id,
        moreItem.name,
        moreItem.textColor,
        moreItem.icon,
        moreItem.iconColor,
        this::onOptionClicked,
        null,
        null
      );
      moreRow.setLayoutParams(new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        Screen.dp(OPTION_HEIGHT_DP)
      ));
      content.addView(moreRow);
    }
  }

  private GradientDrawable createCardBackground () {
    GradientDrawable background = new GradientDrawable();
    background.setColor(Theme.getColor(ColorId.filling));
    background.setCornerRadius(0f);
    background.setStroke(Screen.dp(1f), Theme.getColor(ColorId.text));
    return background;
  }

  private View createDivider () {
    View divider = new View(getContext());
    divider.setBackgroundColor(Theme.getColor(ColorId.text));
    divider.setLayoutParams(new LinearLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      Screen.dp(1f)
    ));
    return divider;
  }

  private void onOptionClicked (View view) {
    int id = view.getId();
    if (id == R.id.btn_messageMore) {
      dismiss.run();
      UI.post(() -> delegate.onOptionItemPressed(view, id), 220L);
      return;
    }
    if (delegate.onOptionItemPressed(view, id)) {
      dismiss.run();
    }
  }

  private void onReactionClick (View view, TGReaction reaction, boolean isLongClick) {
    if (reaction == null || message == null) {
      return;
    }
    if (isLongClick) {
      dismiss.run();
      UI.post(() -> controller.showMessageAddedReactions(message, reaction.type), 220L);
      return;
    }

    Tdlib tdlib = message.tdlib();
    boolean hasReaction = message.getMessageReactions().hasReaction(reaction.type);
    if (Config.DISABLE_ANONYMOUS_NON_OWNER_REACTIONS
      && !hasReaction
      && tdlib.isAnonymousAdminNonCreator(message.getChatId())) {
      controller.context().tooltipManager()
        .builder(view)
        .show(tdlib, R.string.error_ANONYMOUS_REACTIONS_DISABLED)
        .hideDelayed();
      return;
    }
    if (Config.PROTECT_ANONYMOUS_REACTIONS
      && !hasReaction
      && !message.messagesController().callNonAnonymousProtection(
        message.getId() + reaction.getId(),
        controller.context().tooltipManager().builder(view)
      )) {
      return;
    }

    Client.ResultHandler handler = result -> {
      switch (result.getConstructor()) {
        case TdApi.Ok.CONSTRUCTOR:
          UI.post(dismiss);
          break;
        case TdApi.Error.CONSTRUCTOR:
          UI.post(() -> {
            controller.context().tooltipManager()
              .builder(view)
              .show(tdlib, TD.toErrorString(result))
              .hideDelayed(3500, TimeUnit.MILLISECONDS);
          });
          break;
      }
    };
    message.getMessageReactions().toggleReaction(reaction.type, false, true, handler);
  }
}
