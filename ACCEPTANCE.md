# Android v1 acceptance scenarios

Use with PRODUCT.md. Start on the iQOO Neo 7. Repeat gallery permissions, photo selection, menus, and loan reminders on available iQOO, Redmi, POCO, and Samsung test phones.

| Scenario | Expected outcome |
|---|---|
| First use in airplane mode | Create a title-only entry without login or a gallery prompt. Reopen it after restarting. Talk reports that a connection is needed. |
| Deny gallery access | Manual entry and individual photo selection remain available. Discovery explains how to grant access when requested again. |
| Review a gallery containing an unboxing and a family portrait | Product suggestions omit the portrait. Review at most five at once. Add persists only accepted references. Skip and Done create no entries. |
| Manually add a receipt, a non-product photo, or a subscription title | Each can become an entry without a mandatory reason or purchase date. |
| Link paycheck day and unboxing day | Each label opens the chosen day's accessible photos. Widening the window includes neighboring days. For unknown dates the user chooses the day. |
| Delete a source photo or revoke access | The entry and story survive. The app offers relinking and holds no persistent copy of the missing photo. |
| Favorite one of several items and revisit home | The featured card rotates. Rediscovery uses actual display history. A title-only item has a usable card. |
| Hide through either cover menu | Every home section excludes the item, even if favorited. Its collection entry still opens and allows unhiding. With all entries hidden, home offers browse and add. |
| Lend to Dev, record return, then give to Mira | Current status shows the gift. The history preserves each dated action. Outstanding loans and reminders clear on return. Giving away an outstanding loan also clears both. |
| Compare item chat with bottom-bar Talk | The item action shows the text to share and opens chat with that context. Talk starts empty even after an item chat. Inspect outgoing requests for unintended photos, recipients, or unrelated entries. |
| End a chat after declining a save, then repeat and approve | Declining leaves the entry untouched. Approval saves only the displayed sentence. Reopening Talk reveals no transcript. |
| Inspect privacy behavior using synthetic gallery and chat data | Gallery discovery and browsing send no photo content to a server. The app persists no photo files or thumbnails. Verify first-use disclosure against provider settings before enabling cloud chat for testers. |
| Dismiss a feelings prompt or describe immediate danger | Dismissal leaves the user free to browse. An immediate-danger message receives a response encouraging immediate human help. |
