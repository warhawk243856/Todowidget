# My Tasks widget (Android 12+)

## Architecture
AddActivity (Compose, Material 3) and TodoWidget (AppWidgetProvider) both use TaskStore (DataStore).
Every change redraws all widget instances. No services, polling or periodic updates.

RemoteViews with ListView and RemoteCollectionItems: native scrolling, per-row clicks,
and no RemoteViewsService. Dynamic colors and system corner radii come with Android 12.
Glance can also do lists; plain RemoteViews gives direct control with less on top.

## Install
1. Android Studio: Open this folder, let Gradle sync (needs internet, JDK 17).
2. Enable USB debugging on the phone, connect it, press Run.
3. Long-press the home screen > Widgets > My Tasks > drag it out.

## Behaviour
- Tap a circle to complete (the task is deleted). Tap + to add.
- The refresh icon deletes ALL tasks at once, with no confirmation or undo.

## Test checklist
Add 8 tasks and scroll; complete the last one; add a second widget and check both update;
reboot; clear all.
