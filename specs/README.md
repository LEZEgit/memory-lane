# Android v1 build order

Read [product requirements](../PRODUCT.md) first. The list below is one valid topological order. Only the listed prerequisites block a feature. Independent features may proceed together. Wire navigation as destinations become available and run the [cross-feature scenarios](../ACCEPTANCE.md) against the assembled app.

| Feature | Prerequisites |
|---|---|
| [1. Local collection](01-local-collection.md) | None |
| [2. Gallery access](02-gallery-access.md) | None |
| [3. Talk session](03-talk-session.md) | None |
| [4. Manual photo entry](04-manual-photo-entry.md) | 1, 2 |
| [5. Product discovery](05-product-discovery.md) | 4 |
| [6. Revisit a day](06-revisit-a-day.md) | 4 |
| [7. Home and preferences](07-home-and-preferences.md) | 1 |
| [8. Lending and gifting](08-lending-and-gifting.md) | 1 |
| [9. Item chat and saving](09-item-chat-and-saving.md) | 1, 3 |
| [10. Cloud chat integration](10-cloud-chat-integration.md) | 3, 9 and provider selection |
