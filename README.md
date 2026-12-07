# Bank Recall

<img src="assets/bank-recall-logo.png" alt="Bank Recall logo" width="128">

Bank Recall remembers what you last deposited with **Deposit inventory** and **Deposit worn items**, then highlights those items in your bank so you can withdraw them again quickly. It can also show them together in a single Recall view.

Tracking is passive: the plugin only reads your inventory, equipment and bank. It never clicks, withdraws or equips anything for you.

## Using it

1. Deposit your inventory and/or worn items using the bank's own buttons (the deposit box buttons work too).
2. Items still needed are highlighted in the bank. Stackable items show the quantity still required.
3. Click the Recall button next to the bank title to show the Recall view. Click it again to hide it.
4. As you withdraw and equip items, they drop off the list. Once everything is back, the highlights go and the button is dimmed.

## Equipment and inventory

Inventory and worn items are tracked separately and highlighted in different colours (teal and purple by default). If an item is needed for both, its slot is split between the two colours.

Deposits are only recorded when you use the Deposit inventory or Deposit worn items buttons. Depositing individual items by hand is not tracked.

Equipment tracking can be switched off with **Track equipment**, in which case only inventory deposits are remembered.

## Recall button

The Recall button sits next to the bank title. Left-click shows or hides the Recall view. Right-click for more options:

- **Recall All**: inventory and equipment together
- **Recall Equipment**: only worn items
- **Recall Inventory**: only inventory items
- **Clear Recall**: forget everything currently remembered

The withdrawal options are only listed while there is something left to withdraw.

## Settings

| Setting | Default | Description |
| --- | --- | --- |
| Inventory colour | Teal | Highlight for items to withdraw into your inventory |
| Equipment colour | Purple | Highlight for items to withdraw and equip |
| Track equipment | On | Remember worn items deposited with Deposit worn items |
| Highlight style | Outline | **Outline** traces the item; **Box** fills the whole slot |
| Highlight visibility | Always | **Always** highlights in the normal bank view and the Recall view; **Recall only** highlights only while the Recall view is open; **Off** draws no colour highlights |

Both colours support transparency. With visibility set to **Off**, the Recall view still opens and shows the quantity still required.

## Session-only tracking

Nothing is saved to disk. What the plugin remembers is cleared when you log out, switch RuneScape profile, disable the plugin or use **Clear Recall**.

## Bank Tags

The Recall view is built on the built-in Bank Tags plugin, which Bank Recall depends on. It opens a temporary tab that is not saved as one of your own tags.

If Bank Tags is disabled, the Recall button and Recall view are not available. Highlights in the normal bank view still work when **Highlight visibility** is **Always**.

## Limitations

- Only bank-wide deposit buttons are tracked, as described above.
- Highlights are drawn on the standard bank item grid only.
- Placeholders are ignored, so an item only counts as available when you actually have it in the bank.
- Tracking is per session. Nothing carries over after logging out or restarting the client.
