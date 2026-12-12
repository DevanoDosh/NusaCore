package id.devano.nusacore.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class ItemBuilder {
    private final ItemStack item;

    public ItemBuilder(Material m) { this(m, 1); }

    public ItemBuilder(Material m, int amount) { item = new ItemStack(m, amount); }

    public ItemBuilder name(String name) {
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Msg.color(name));
        item.setItemMeta(meta);
        return this;
    }

    public ItemBuilder lore(String... lines) {
        ItemMeta meta = item.getItemMeta();
        List<String> lore = new ArrayList<>();
        for (String l : lines) lore.add(Msg.color(l));
        meta.setLore(lore);
        item.setItemMeta(meta);
        return this;
    }

    public ItemStack build() { return item; }
}
