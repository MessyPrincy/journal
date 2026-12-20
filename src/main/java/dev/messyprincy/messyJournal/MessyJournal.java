package dev.messyprincy.messyJournal;

import dev.messyprincy.messyJournal.commands.JournalCommands;
import dev.messyprincy.messyJournal.commands.TownBoardCommand;
import dev.messyprincy.messyJournal.listeners.AdvancementListener;
import dev.messyprincy.messyJournal.listeners.InventoryListener;
import dev.messyprincy.messyJournal.inventory.config.JournalConfigManager;
import dev.messyprincy.messyJournal.listeners.PlayerInteractListener;
import dev.messyprincy.messyJournal.progress.ProgressUtils;
import dev.messyprincy.messyJournal.towns.TownBoardListener;
import dev.messyprincy.messyJournal.towns.TownBoardStorage;
import dev.messyprincy.messyJournal.towns.TownMessageBoard;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;
import com.alessiodp.parties.api.Parties;
import com.alessiodp.parties.api.interfaces.PartiesAPI;

import java.sql.SQLException;


public final class MessyJournal extends JavaPlugin {
    public static MessyJournal instance;
    public static final String JOURNAL = "journal.yml";
    public static final String CATEGORY_TEMPLATE = "categories/_template.yml";
    private PartiesAPI partiesAPI;
    private TownMessageBoard townMessageBoard;
    private TownBoardStorage townBoardStorage;

    @Override
    public void onEnable() {
        instance = this;

        ProgressUtils.init();

        saveResource(JOURNAL, false);
        saveResource(CATEGORY_TEMPLATE, false);

        JournalConfigManager.load();

        this.getServer().getPluginManager().registerEvents(new InventoryListener(), this);
        this.getServer().getPluginManager().registerEvents(new PlayerInteractListener(), this);
        this.getServer().getPluginManager().registerEvents(new AdvancementListener(), this);
        this.getServer().getPluginManager().registerEvents(new TownBoardListener(), this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(new JournalCommands().build());
            event.registrar().register(new TownBoardCommand(this).build());
        });

        partiesAPI = Parties.getApi();
        townBoardStorage = new TownBoardStorage(this);

        try {
            townBoardStorage.initialize();
        } catch (Exception e) {
            getLogger().severe("Failed to initialize town board database!");
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        townMessageBoard = new TownMessageBoard(
                this,
                partiesAPI,
                townBoardStorage
        );

        try {
            townBoardStorage.initialize();
            getLogger().info("Town board database initialized.");
        } catch (Exception e) {
            getLogger().severe("Failed to initialize town board database!");
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getLogger().info("Meßy's Journal was enabled");
    }

    @Override
    public void onDisable() {
        if (townBoardStorage != null) {
            try {
                townBoardStorage.close();
            } catch (SQLException e) {
                getLogger().severe("Failed to close town board database!");
                e.printStackTrace();
            }
        }
        getLogger().info("Meßy's Journal was disabled");
    }

    public TownMessageBoard getTownMessageBoard() {
        return townMessageBoard;
    }
}
