# EnjoyerSAN changelog
## v2.1.1

- bugfixes

## v2.1.0

- **Blocked tags, as many as you like.** Open any tag's menu and choose **Block tag**: posts with it disappear
  everywhere at once, with **Undo**. Works without signing in and has no limit. Manage the list in
  Settings → Blocked tags, where you can also type tags to block. (Blacklisting on your Sankaku account is still
  there too, as **Blacklist on Sankaku account…**.)
- **Rating switches:** Settings → Blocked tags has a switch each for **Safe**, **Questionable** and **Explicit**
  posts. Switch one off and its posts disappear everywhere at once; switch all three off and nothing shows at all,
  handy when using the app around others.
- **Install updates from inside the app:** Settings → Updates → **Check now**, then **Install update**. EnjoyerSAN
  downloads the new version from its GitHub release and opens Android's installer; your data stays.

## v2.0.0

**A new, faster EnjoyerSAN.** The app is rebuilt on Tessera, an open-source Sankaku client, instead of the old code.
It installs over the 1.0 betas and keeps the same name and icon. Your old settings, blocked tags and followed tags
don't carry over; you'll sign in once more.

What's in it now:
- **Fast browsing and search** with tag suggestions, posts opened in tabs, and saved tabs and searches.
- **Your Sankaku account:** sign in to bookmark (♥), rate with stars and react. Actions made while offline are sent later.
- **Following** and **For you** feeds that remember where you stopped and mark what you haven't seen.
- **Books** (Sankaku's pools) that remember your place and which ones you finished.
- **Videos** with a volume setting and a cache, and a queue of posts to look at later.
- Saving originals to Download/EnjoyerSAN.
- **Videos (MP4, WebM) never start by themselves:** tap the big ▶ to play. Leaving a video pauses it, and it stays
  paused when you come back. GIFs and silent animations still play on their own.

**Fixed:** rating a post with stars gave "error 200". Ratings are now sent the way Sankaku expects.

Still always on: questionable and explicit posts tagged as showing children (loli, shota and similar) are never
shown, opened or saved.

Coming back in the next versions: blocked tags with block-on-hold, your own save folder and Save all, rating
ribbons and the play corner, site-style tags, the left-handed layout and in-app installing of
updates.

## v1.0.0-beta6

- **Home** no longer shows a line of text above the posts; the posts start right at the top.
- **More room for posts:** thinner gaps between previews and around the edges in every list.

## v1.0.0-beta5

**Fixes**
- **Space rows load again.** Each followed tag now fills its row, more posts load as you swipe a row sideways, and a row that fails shows **Try again**. EnjoyerSAN also sends at most a few requests at a time and waits and retries when Sankaku asks it to slow down.
- Searches no longer skip posts that Sankaku found through another name of the tag you searched.

**Videos only play when you tap**
- MP4 and WebM videos show their preview with a big ▶ (and their length). Nothing plays, and no sound starts, until you tap it. Swiping to another post pauses the video.
- GIFs and other silent animations keep playing on their own.

**Stars and hearts, like on Sankaku**
- The stats box beside a post now has **★ stars** under the ♥ heart: tap it to give the post 1–5 stars on your Sankaku account. It shows your rating, or the post's average if you haven't rated it.
- ♥ is your Sankaku bookmark (favorite), as before.

**Tags like on the website**
- Tags use Sankaku's colors (artist red, copyright purple, character green, general orange…) and show how many posts each has.
- Each tag is a full-width row, easy to hit.
- The 9 biggest tags show first; **Show all tags** opens every tag, grouped by kind in the site's order (copyright, studio, character, artist, medium, general, genre, meta).
- Tap a tag to search it; hold it to block it on the spot (Undo at the bottom).

**Parent and child posts**
- When a post has a parent or children, a folded section right below the picture shows them. Its title says what the post has: **Parent post**, **Child posts**, or **Parent and child posts**.

## v1.0.0-beta4

**Tabs that each do their own job**
- **Home** is only about your interests: the tags you follow, then the artists, series and characters you like and open most. It also learns from your newest Sankaku likes, so it knows your taste right away. It never falls back to Popular any more; with no interests yet it tells you how to add some.
- **Latest** is everything newest first, in every rating and every kind, with **All / Pictures / Videos / GIFs** chips at the top.
- **Popular** stays Sankaku's popular list, separate from Home.
- **Space** is now about the **tags you follow**: one row per followed tag or search. ⋮ on a row unfollows it.
- **Liked** goes **page by page, 10 posts per page**, with **Previous** and **Next** buttons. Only the page you're on loads, and you can go as deep into your likes as you want.

**Following and blocking**
- **Follow** any tag or whole search with the **Follow** button at the top of its results. Your old starred tags became followed tags.
- **Hold a tag to block it on the spot.** Posts with it disappear at once; **Undo** shows at the bottom for a few seconds. Hold a blocked tag (⊘) to unblock it.
- Profile lists your followed tags; tap ✕ to unfollow.

**Searches with no limit on terms**
- Search with **as many tags as you like**. EnjoyerSAN sends only the rarest one to Sankaku and checks every other term itself on each post, so Sankaku's tag limit no longer applies. Rare combinations can take longer; the list shows how many posts it has looked through, and offers **Keep searching** after every 400.
- `-tag` excludes, `tag*` matches any tag starting with that text, and the Rating, Kind (pictures, videos, GIFs) and Sort chips work with any number of tags.

**Related posts**
- Every post page has a **Related posts** section that folds open and closed (tap it). It shows Sankaku's recommendations for that post, or more from the same artist, character or series, and loads only when you open it.

## v1.0.0-beta3

A new look that follows EnjoyerPXV's layout, plus the rest of its features.

**New layout (same places as EnjoyerPXV)**
- **Bottom tabs:** Home, Liked, Latest, Space, and Popular at the far right. Tap the open tab again to refresh it.
- **Your profile button** at the top-left (your initial once logged in) and **search** at the top-right.
- **Post page:** opening a post now shows its page, not just the picture: the picture on top, then the info card with a **stats box** beside it (♥ like with its count, ↓ save), then the tags and the upload date. Swipe left and right to move between posts. Tap the picture (or ⛶) for full screen.
- With the **left-handed layout**, the stats box moves to the left and the full-screen buttons to the bottom-left.

**New features**
- **Home leans to what you like:** it mixes posts from your starred tags and the artists, series and characters you open and like most. Until it knows your taste it shows Popular. The line at the top says which tags it picked from.
- **Space:** a row of posts for each tag you like, plus a **Recently viewed** row. Each row loads only when you scroll to it; **See all** opens the full list.
- **Recently viewed:** every post you open is remembered (up to 500), under Profile → Recently viewed or in Space. Sankaku doesn't share a viewing history with apps, so this list is kept on your phone.
- **Save all:** the ⤓ button on Liked, Latest, Popular, search results and Recently viewed saves every post in the list, **into one ZIP or into your folder**. It can load the rest of the list first (up to 500). A progress pop-up shows how it's going; you can hide it and keep browsing.
- **Translation notes:** posts with notes get a **Show translation notes** button. The notes appear as boxes on the picture; tap a box to read it.
- **Profile page:** your account, Liked posts, Recently viewed, starred tags, blocked tags, settings and about.
- **Copy, open or share a post's link** from the ⋮ menu on the post page. Tap the post ID to copy it.

**Modern look and faster loading**
- Rounder cards and buttons, filled round buttons, a colored tab bar, and floating rounded buttons in full screen.
- **Lazy loading:** pictures load only as they scroll into view, with a soft shine where they're coming. Lists load page by page as you scroll. Pictures are cached (up to 512 MB) so going back is instant.
- Picture links from Sankaku expire after a few hours. Old ones (for example in Recently viewed) now refresh by themselves, and saving retries with a fresh link.

**Changes**
- Tags show with spaces instead of underscores. "Favorite tag" is now **Star tag**.

## v1.0.0-beta2

- **Fixed:** Latest, Popular and searches could stop with an "id should be quoted" error. Posts that Sankaku sends in an unusual format now load normally, and one odd post can no longer block a whole page.

## v1.0.0-beta1

The first version of EnjoyerSAN, a Sankaku client for Android in the same style as EnjoyerPXV.

**Browsing**
- **Home** with three tabs: Latest, Favorites (your Sankaku favorites) and Popular at the far right.
- **Search** by several tags at once, with suggestions as you type, `-tag` to exclude, a rating filter (safe, questionable, explicit) and sorting (newest, popular, best score). Favorite tags and recent searches sit under the search box.
- **Viewer:** swipe between posts, pinch to zoom, tap to hide the buttons. Videos play inside the app, GIFs move.
- **Tags:** the ⓘ button lists every tag of a post, grouped by artist, copyright, character and so on. Tap a tag to search it; hold it to favorite or block it.

**Saving originals**
- **Hold any preview** or tap its **↓ arrow** to save the original file (pictures, GIFs and videos in their real format).
- The first time, pick a save folder; EnjoyerSAN remembers it.
- File names: post ID, post ID + artist, or MD5 (Settings → Downloads).

**Your account**
- **Log in** with your Sankaku username or email. Favorite posts with the ♥ button.
- **Import your Sankaku blacklist** into blocked tags (Settings → Blocking & filters).

**Look**
- Matte dark gray theme with an orange accent.
- **Corner ribbons** on previews only: green safe, yellow questionable, red explicit; a **blue ▶ triangle** in the top-left corner for videos and GIFs.
- **Left-handed layout**, 1–5 columns, ribbon size.

**Getting around**
- Back always goes to the previous page; a **home button** on every screen.

**Updates**
- **Update button** on Home and an **Install update** button in the update pop-up: downloads and opens Android's installer.
