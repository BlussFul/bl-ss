package com.blussful.ss.listeners;

import com.blussful.ss.managers.CheckManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Iterator;

public class ChatIsolationListener implements Listener {

    private final CheckManager checkManager;

    public ChatIsolationListener(CheckManager checkManager) {
        this.checkManager = checkManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChatReceive(AsyncPlayerChatEvent event) {
        Player sender = event.getPlayer();
        
        // If sender is being checked, their messages are handled by PlayerCheckListener
        if (checkManager.isPlayerChecked(sender.getUniqueId())) {
            return;
        }
        
        // Remove checked players from recipients so they don't see regular chat
        // EXCEPT if the sender is their checker
        Iterator<Player> recipients = event.getRecipients().iterator();
        while (recipients.hasNext()) {
            Player recipient = recipients.next();
            if (checkManager.isPlayerChecked(recipient.getUniqueId())) {
                // Check if sender is the checker of this recipient
                java.util.UUID checkerId = checkManager.getChecker(recipient.getUniqueId());
                if (checkerId != null && checkerId.equals(sender.getUniqueId())) {
                    // Don't remove - let them see checker's messages
                    continue;
                }
                // Remove from recipients - they shouldn't see this message
                recipients.remove();
            }
        }
    }
}
