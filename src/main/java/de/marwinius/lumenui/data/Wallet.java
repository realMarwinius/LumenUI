package de.marwinius.lumenui.data;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.logging.Logger;

/** Money for the shop and quest rewards: Vault if installed, otherwise LumenUI's own coins. */
public interface Wallet {

    double balance(Player p);

    boolean withdraw(Player p, double amount);

    void deposit(Player p, double amount);

    String name();

    static Wallet create(PlayerData data, double startingCoins, Logger log) {
        Wallet vault = VaultWallet.tryCreate(log);
        if (vault != null) return vault;
        log.info("Vault economy not found, using LumenUI coins.");
        return new CoinWallet(data, startingCoins);
    }

    final class CoinWallet implements Wallet {
        private final PlayerData data;
        private final double starting;

        CoinWallet(PlayerData data, double starting) {
            this.data = data;
            this.starting = starting;
        }

        @Override
        public double balance(Player p) {
            return data.coins(p, starting);
        }

        @Override
        public boolean withdraw(Player p, double amount) {
            double bal = balance(p);
            if (bal < amount) return false;
            data.setCoins(p, bal - amount);
            return true;
        }

        @Override
        public void deposit(Player p, double amount) {
            data.setCoins(p, balance(p) + amount);
        }

        @Override
        public String name() {
            return "LumenUI coins";
        }
    }

    /** Talks to Vault by reflection, so Vault is not needed to build or run LumenUI. */
    final class VaultWallet implements Wallet {
        private final Object economy;
        private final Method getBalance;
        private final Method withdraw;
        private final Method deposit;
        private final Method success;

        private VaultWallet(Object economy, Class<?> type) throws ReflectiveOperationException {
            this.economy = economy;
            this.getBalance = type.getMethod("getBalance", OfflinePlayer.class);
            this.withdraw = type.getMethod("withdrawPlayer", OfflinePlayer.class, double.class);
            this.deposit = type.getMethod("depositPlayer", OfflinePlayer.class, double.class);
            this.success = withdraw.getReturnType().getMethod("transactionSuccess");
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        static Wallet tryCreate(Logger log) {
            if (Bukkit.getPluginManager().getPlugin("Vault") == null) return null;
            try {
                Class type = Class.forName("net.milkbowl.vault.economy.Economy");
                RegisteredServiceProvider rsp = Bukkit.getServicesManager().getRegistration(type);
                if (rsp == null) return null;
                log.info("Hooked into Vault economy.");
                return new VaultWallet(rsp.getProvider(), type);
            } catch (Throwable t) {
                log.warning("Could not hook into Vault: " + t);
                return null;
            }
        }

        @Override
        public double balance(Player p) {
            try {
                return (double) getBalance.invoke(economy, p);
            } catch (ReflectiveOperationException e) {
                return 0;
            }
        }

        @Override
        public boolean withdraw(Player p, double amount) {
            try {
                if (balance(p) < amount) return false;
                Object response = withdraw.invoke(economy, p, amount);
                return (boolean) success.invoke(response);
            } catch (ReflectiveOperationException e) {
                return false;
            }
        }

        @Override
        public void deposit(Player p, double amount) {
            try {
                deposit.invoke(economy, p, amount);
            } catch (ReflectiveOperationException ignored) {
            }
        }

        @Override
        public String name() {
            return "Vault";
        }
    }
}
