# Memory Lane

## Purpose

Help someone revisit a chapter of their life through something they bought. A phone can recall a first major earning. A secondhand RAM upgrade can recall trying something new. An ordinary purchase can bring back what life looked like that week, even when the reason for buying it is forgotten.

## Requirements from the brief

- Start with the phone gallery. Cloud photo libraries are outside v1.
- Ask for gallery access. With permission, suggest product photos for review. Family and friend photos are excluded from automatic product suggestions.
- Add a suggestion only after the user accepts it. Support manual entry, including receipts and digital purchases.
- Let users explore photos around a purchase date. Keep the original photos in the user's gallery. The app must not store copies of users' photos.
- Keep discovery playful, low effort, and easy to leave.
- Provide a comforting conversational experience. Invite sharing gently and ask before remembering personal context.

## Android v1

- Target the founder's iQOO Neo 7 first. Friends using iQOO, Redmi, POCO, and Samsung phones are the initial test audience. The memory lane works offline without sign-in. Store entry metadata and gallery references locally. Device-loss recovery is outside v1.
- On first launch, offer to add one item before requesting a gallery scan. On return, show one familiar item with its photo and an excerpt from the user's story when available. Offer Revisit that day, browse, add, and talk. A mood check-in is optional.
- Accept either a photo or a short title. A story is optional. Accept exact, approximate, or unknown dates. Suggest the photo date when available and allow the user to change it or link a personally meaningful date. Manual choices override the detector.
- Open nearby personal photos only when the user chooses Revisit that day. Start on the chosen day, offer to widen to a week, and pin a reference only on request. Preserve written memories when a photo becomes unavailable and offer to relink it.
- Give users a way to favor an item or see it less often. Personalize future home visits and occasionally resurface entries they have not seen recently in You also bought these. Keep preference and viewing history distinct.
- Offer actions from an item's photo or entry. Support Lent to and Gave away with typed recipient names. For loans, support an optional reminder date, a list of outstanding loans, and Mark returned. Keep the underlying memory accessible.
- Run chatbot inference remotely. Keep chat optional and ask before saving personal context.

## Interaction rules

- Long-press a cover to open its actions menu. The expanded item offers the same controls through a visible three-dot button. Include Favorite, Show less, and Hide from home alongside lending and gifting. Allow users to reverse their choices in the collection.
- Hidden entries are ineligible for every home section. Rotate the featured item when another eligible entry exists. Favor favorites over time, reduce exposure for Show less, and use local last-shown history for occasional rediscovery. A missing rating conveys no recency information.
- Support multiple optional labeled dates. Keep Add another date in editing. Open nearby photos for the selected date. Ask the user to choose a day when the date is approximate or unknown.
- Discover products on-device when the user requests it. Review at most five candidates at a time with Add, Skip, and Done. Favor precision. Declining broad access leaves individual photo selection and title-only entry available.
- Keep a dated action history per item. Display its current status. Returning or giving away a loaned item closes the loan and cancels its reminder.
- Bottom-bar Talk opens a fresh chat with no item context. Add this to chat on an item opens a chat with that item in context. Show the exact title/story text beside the explicit sharing action so one deliberate tap suffices. Exclude photos, other entries, and action history from the payload.
- Explain cloud processing and the provider's verified retention terms before first transmission. Keep conversation state session-only. Ask separately before saving an exact quoted sentence to a local entry. Keep credentials on the backend and omit chat content from application logs.
- Within chat, invite the user to talk about a memory or their day. Prompts are skippable. Omit unsolicited mood notifications and streaks. If the user describes immediate danger, prioritize reaching immediate human support.
