# Bank Recall

<img src="assets/bank-recall-logo.png" alt="Bank Recall logo" width="96">

Deposited your gear and inventory to swap setups? Bank Recall highlights exactly what you need to withdraw to get them back, and gathers it all in a single Recall view.

## How it works

Deposit with the bank's **Deposit inventory** and **Deposit worn items** buttons. Bank Recall remembers what left your inventory and equipment and highlights those items in your bank. Open the Recall view to see only the items you still need.

| Normal bank | Recall view |
| :---: | :---: |
| <img src="assets/screenshots/bank-outline.png" alt="Bank with outline highlights" width="400"> | <img src="assets/screenshots/recall-outline.png" alt="Recall view with outline highlights" width="400"> |

- Inventory and equipment use separate colours. The colours in the screenshots are examples and can be changed in the settings.
- Any item you need more than one of shows a quantity label, whether or not it stacks.
- Highlights clear as you withdraw items. Equipment counts as recovered once it is back in your inventory; you do not need to wear it. An open Recall view keeps its item list as you withdraw, until you hide and show it again; recording a new deposit does refresh it.
- Click the Recall button in the bank's title bar, beside the close button, to show or hide the Recall view.

Only the bank-wide deposit buttons (and their deposit box equivalents) are tracked. Depositing individual items by hand is not.

## Highlight styles

**Outline** is the default and traces each item. **Box** fills the whole slot.

| Normal bank | Recall view |
| :---: | :---: |
| <img src="assets/screenshots/bank-box.png" alt="Bank with box highlights" width="400"> | <img src="assets/screenshots/recall-box.png" alt="Recall view with box highlights" width="400"> |

- Box colours support transparency, so you can choose how strongly the slot is filled.
- Outline always uses fully opaque colours; transparency is ignored.

### Shared items

An item needed for both inventory and equipment is split between the two colours.

<img src="assets/screenshots/shared-item.png" alt="An item highlighted in both the inventory and equipment colours" width="148">

## Recall options

Left-click the Recall button to show or hide the Recall view. Right-click it for more options:

<img src="assets/screenshots/recall-menu.png" alt="The Recall button right-click menu" width="239">

- **Recall All**: inventory and equipment together
- **Recall Equipment**: only worn items
- **Recall Inventory**: only inventory items
- **Clear Recall**: forget everything currently remembered

The Recall All, Equipment and Inventory options are only listed while there is something left to withdraw.

When something has been remembered but nothing is left to withdraw, the button stays dimmed. Left-clicking it does nothing (the menu reads **Nothing to recall**), and right-clicking it offers **Clear Recall**. With no history at all the button is disabled.

## Settings

<img src="assets/screenshots/settings.png" alt="The Bank Recall settings panel" width="238">

The colours in this screenshot are customised examples, not the defaults. The defaults are listed below.

| Setting | Default | Description |
| --- | --- | --- |
| Inventory colour | Teal | Highlight for items to withdraw into your inventory |
| Equipment colour | Purple | Highlight for items to withdraw and equip |
| Track equipment | On | Also remember worn items deposited with Deposit worn items. When off, only inventory deposits are tracked, and turning it off forgets any worn items already remembered (inventory history is kept) |
| Highlight style | Outline | **Outline** or **Box** |
| Highlight visibility | Always | **Always** highlights in the normal bank and the Recall view; **Recall only** highlights only while the Recall view is open; **Off** draws no colour highlights |

With visibility set to **Off**, the Recall view still shows the quantity still required.

## Deposit tracking

Bank Recall confirms a deposit from your own inventory and worn items, not from the bank. After you click a deposit button it watches for items to leave your inventory or equipment, and records the quantities that left.

- A successful deposit replaces what was remembered for that container: Deposit inventory replaces the inventory, Deposit worn items replaces the equipment.
- A deposit that does nothing, such as clicking with nothing to deposit or with a full bank, keeps your earlier history.
- A partial deposit records only the items that actually left.
- Deposit inventory followed straight away by Deposit worn items is recorded in the order you clicked. If one of them fails, the other can take a few game ticks longer to appear.

Because the bank itself is not checked, there are limits:

- Items that leave your inventory or equipment for another reason within about three game ticks of the click, such as dropping or eating, can be recorded as deposited.
- A deposit whose items have not left within about three game ticks of the click is dropped, even if nothing else changes. If the game is slower than that to update your inventory or equipment, the deposit is not recorded.

## Session-only history

Your settings are saved as normal, but recall history is not. What Bank Recall remembers lives in memory only and is cleared when you log out, switch RuneScape profile, disable the plugin or choose **Clear Recall**. Turning off **Track equipment** clears only the remembered worn items.

## Bank Tags

The Recall view and button need RuneLite's **Bank Tags** plugin, which Bank Recall depends on. It uses a temporary tab that is not saved as one of your own tags.

Without Bank Tags there is no Recall button or view, but highlights in the normal bank still work when **Highlight visibility** is **Always**.

## Recently Banked Items

Bank Recall highlights also appear inside the Recently Banked Items view when **Highlight visibility** is **Always**. That plugin lays the bank out itself, so Recall steps aside while its Recent Items view is open:

- Opening Recent Items closes the Recall view. What Bank Recall remembers is kept.
- Recall cannot be opened over Recent Items. While it is open the Recall button is dimmed and, if anything is remembered, its menu reads **Close Recent Items first**; close Recent Items to use Recall again.

## Notes

- Tracking is passive. Bank Recall only reads your inventory, equipment and bank; it never clicks, withdraws or equips anything for you.
- Placeholders are ignored, so an item only counts as available when it is actually in your bank.
- Highlights are drawn on the standard bank item grid only.
- Bank Recall displays the quantities still required but does not change the bank's own withdrawal options. Withdraw-All and Withdraw-All-but-one act on the actual bank stack, not the recalled quantity. Use Withdraw-X to take the exact quantity when you need it.

## Installation

In RuneLite, open the Plugin Hub, search for **Bank Recall** and install it.

## License

BSD 2-Clause. See [LICENSE](LICENSE).
