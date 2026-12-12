package id.devano.nusacore.game;

import id.devano.nusacore.util.ItemBuilder;
import id.devano.nusacore.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Toko BedWars sederhana (berupa chest GUI, jadi juga bisa dipakai pemain Bedrock lewat Geyser). */
public final class ShopGui {

    record Offer(int slot, Material item, int amount, Material currency, int price, String name, String kind) { }

    private static final List<Offer> OFFERS = List.of(
            // Blok
            new Offer(10, Material.WHITE_WOOL, 16, Material.IRON_INGOT, 4, "&fWool x16", "wool"),
            new Offer(11, Material.OAK_PLANKS, 16, Material.GOLD_INGOT, 4, "&6Kayu x16", "item"),
            new Offer(12, Material.END_STONE, 12, Material.IRON_INGOT, 24, "&eEnd Stone x12", "item"),
            new Offer(13, Material.OBSIDIAN, 4, Material.EMERALD, 4, "&5Obsidian x4", "item"),
            // Senjata
            new Offer(19, Material.STONE_SWORD, 1, Material.IRON_INGOT, 10, "&7Pedang Batu", "item"),
            new Offer(20, Material.IRON_SWORD, 1, Material.GOLD_INGOT, 7, "&fPedang Besi", "item"),
            new Offer(21, Material.DIAMOND_SWORD, 1, Material.EMERALD, 4, "&bPedang Berlian", "item"),
            new Offer(22, Material.BOW, 1, Material.GOLD_INGOT, 12, "&ePanah", "item"),
            new Offer(23, Material.ARROW, 8, Material.GOLD_INGOT, 2, "&fAnak Panah x8", "item"),
            // Armor
            new Offer(28, Material.CHAINMAIL_BOOTS, 1, Material.IRON_INGOT, 24, "&7Armor Chainmail", "armor_chain"),
            new Offer(29, Material.IRON_BOOTS, 1, Material.GOLD_INGOT, 12, "&fArmor Besi", "armor_iron"),
            new Offer(30, Material.DIAMOND_BOOTS, 1, Material.EMERALD, 6, "&bArmor Berlian", "armor_diamond"),
            // Alat & lain-lain
            new Offer(14, Material.SHEARS, 1, Material.IRON_INGOT, 20, "&fGunting", "item"),
            new Offer(15, Material.STONE_PICKAXE, 1, Material.IRON_INGOT, 10, "&7Beliung Batu", "item"),
            new Offer(16, Material.IRON_PICKAXE, 1, Material.GOLD_INGOT, 3, "&fBeliung Besi", "item"),
            new Offer(24, Material.GOLDEN_APPLE, 1, Material.GOLD_INGOT, 3, "&6Apel Emas", "item"),
            new Offer(25, Material.TNT, 1, Material.GOLD_INGOT, 4, "&cTNT", "item"),
            new Offer(31, Material.ENDER_PEARL, 1, Material.EMERALD, 4, "&3Ender Pearl", "item"),
            new Offer(32, Material.WATER_BUCKET, 1, Material.GOLD_INGOT, 3, "&9Ember Air", "item")
    );

    private ShopGui() {}

    public static class Holder implements InventoryHolder {
        public final BedWarsGame game;
        Holder(BedWarsGame game) { this.game = game; }
        @Override public Inventory getInventory() { return null; }
    }

    private static String currencyName(Material m) {
        return switch (m) {
            case IRON_INGOT -> "&fBesi";
            case GOLD_INGOT -> "&6Emas";
            case DIAMOND -> "&bBerlian";
            case EMERALD -> "&2Emerald";
            default -> m.name();
        };
    }

    public static void open(Player p, BedWarsGame game) {
        Inventory inv = Bukkit.createInventory(new Holder(game), 45, "Toko BedWars");
        for (Offer o : OFFERS) {
            inv.setItem(o.slot, new ItemBuilder(o.item, o.amount).name(o.name)
                    .lore("&7Harga: &e" + o.price + " " + currencyName(o.currency), "", "&aKlik untuk membeli").build());
        }
        p.openInventory(inv);
    }

    public static void click(Player p, BedWarsGame game, int slot) {
        Offer offer = null;
        for (Offer o : OFFERS) if (o.slot == slot) offer = o;
        if (offer == null) return;

        if (!p.getInventory().containsAtLeast(new ItemStack(offer.currency), offer.price)) {
            Msg.send(p, "&cResource kamu tidak cukup! Butuh &e" + offer.price + " " + currencyName(offer.currency));
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        p.getInventory().removeItem(new ItemStack(offer.currency, offer.price));

        BedWarsGame.Team team = game.teamOf(p);
        switch (offer.kind) {
            case "wool" -> {
                Material wool = team != null ? team.color.wool : Material.WHITE_WOOL;
                p.getInventory().addItem(new ItemStack(wool, offer.amount));
            }
            case "armor_chain" -> game.setArmor(p, Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS);
            case "armor_iron" -> game.setArmor(p, Material.IRON_LEGGINGS, Material.IRON_BOOTS);
            case "armor_diamond" -> game.setArmor(p, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS);
            default -> p.getInventory().addItem(new ItemStack(offer.item, offer.amount));
        }
        Msg.send(p, "&aKamu membeli " + offer.name);
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.5f);
    }

}
