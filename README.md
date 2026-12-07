# Bank Recall

<img src="assets/bank-recall-logo.png" alt="Bank Recall logo" width="96">

Bank Recall remembers what you last deposited with **Deposit inventory** and **Deposit worn items**, then highlights those items in your bank so you can withdraw them again quickly. A Recall view gathers them in one place.

Tracking is passive: the plugin only reads your inventory, equipment and bank. It never clicks, withdraws or equips anything for you.

<img src="assets/screenshots/recall-outline.png" alt="The Recall view listing equipment and inventory items to withdraw, with outline highlights" width="420">

*The Recall view. Highlight colours are customisable; the colours shown here are not the defaults.*

## Using it

1. Deposit your inventory and/or worn items with the bank's own buttons. The deposit box buttons work too.
2. Items you still need are highlighted in the bank. Stackable items show the quantity still required.
3. Click the Recall button next to the bank title to show the Recall view, and click it again to hide it.
4. As you withdraw and equip items they drop off the list. Once everything is back, the highlights go and the button is dimmed.

Deposits are only recorded through the Deposit inventory and Deposit worn items buttons. Depositing individual items by hand is not tracked.

## Highlight styles

**Outline** is the default style and traces the item. **Box** fills the whole slot. Inventory and equipment items use separate colours, so you can tell at a glance where each item belongs.

| Outline (default) | Box |
| :---: | :---: |
| <img src="assets/screenshots/bank-outline.png" alt="Bank with outline highlights" width="380"> | <img src="assets/screenshots/bank-box.png" alt="Bank with box highlights" width="380"> |

<img src="assets/screenshots/recall-box.png" alt="The Recall view with box highlights" width="380">

*The Recall view in Box style.*

- **Box** colours support transparency, so you can choose how strongly the slot is filled.
- **Outline** always draws fully opaque colours; transparency is ignored.
- Highlight colours in the screenshots are examples. Both colours can be changed in the settings. The defaults are teal for inventory and purple for equipment.

### Shared items

If an item is needed for both inventory and equipment, its highlight is split between the two colours.

<img src="assets/screenshots/shared-item.png" alt="An item highlighted in both the inventory and equipment colours" width="203">

## Recall options

The Recall button sits next to the bank title. Left-click shows or hides the Recall view. Right-click for more options:

<img src="assets/screenshots/recall-menu.png" alt="The Recall button right-click menu" width="267">

- **Recall All**: inventory and equipment together
- **Recall Equipment**: only worn items
- **Recall Inventory**: only inventory items
- **Clear Recall**: forget everything currently remembered

The withdrawal options are only listed while there is something left to withdraw.

## Configuration

<img src="assets/screenshots/settings.png" alt="The Bank Recall settings panel" width="238">

| Setting | Default | Description |
| --- | --- | --- |
| Inventory colour | Teal | Highlight for items to withdraw into your inventory |
| Equipment colour | Purple | Highlight for items to withdraw and equip |
| Track equipment | On | Remember worn items deposited with Deposit worn items. When off, only inventory deposits are tracked |
| Highlight style | Outline | **Outline** or **Box** |
| Highlight visibility | Always | **Always** highlights in the normal bank view and the Recall view; **Recall only** highlights only while the Recall view is open; **Off** draws no colour highlights |

With visibility set to **Off**, the Recall view still opens and shows the quantity still required.

## Session-only tracking

Nothing is saved to disk. What the plugin remembers is cleared when you log out, switch RuneScape profile, disable the plugin or choose **Clear Recall**.

## Bank Tags

The Recall view is built on RuneLite's Bank Tags plugin, which Bank Recall depends on. It opens a temporary tab that is not saved as one of your own tags.

If Bank Tags is disabled, the Recall button and Recall view are not available. Highlights in the normal bank view still work when **Highlight visibility** is **Always**.

## Limitations

- Only the bank-wide deposit buttons are tracked.
- Highlights are drawn on the standard bank item grid only.
- Placeholders are ignored, so an item only counts as available when it is actually in your bank.
- Tracking lasts for the current session only.

## Installation

In RuneLite, open the Plugin Hub, search for **Bank Recall** and install it.

## License

BSD 2-Clause. See [LICENSE](LICENSE).
