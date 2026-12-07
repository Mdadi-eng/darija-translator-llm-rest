// Service worker: context-menu entry + opening the side panel with the selected text.
const MENU_ID = "translate-darija";

chrome.runtime.onInstalled.addListener(() => {
  chrome.contextMenus.create({
    id: MENU_ID,
    title: 'Translate to Darija: "%s"',
    contexts: ["selection"],
  });
  // Clicking the toolbar icon also opens the side panel.
  chrome.sidePanel.setPanelBehavior({ openPanelOnActionClick: true }).catch(console.error);
});

chrome.contextMenus.onClicked.addListener((info, tab) => {
  if (info.menuItemId !== MENU_ID || !tab) return;
  // open() must be called synchronously inside the user gesture.
  const opened = chrome.sidePanel.open({ tabId: tab.id });
  // The selected text is copied automatically and handed to the panel.
  chrome.storage.session
    .set({ pendingText: info.selectionText || "", pendingAt: Date.now() })
    .catch(console.error);
  opened.catch(console.error);
});
