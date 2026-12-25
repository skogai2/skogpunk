package com.example.data

import com.example.data.local.ModMutatorEntity
import com.example.model.ArenaModifiers
import com.example.model.Cabinet
import com.example.model.Quest
import com.example.model.Step

object QuestsRepository {

    val questFirstBoot = Quest(
        id = "first-boot",
        title = "First boot: tame the chores",
        cabinet = Cabinet.SUDO_HERO,
        description = "System boot sequence, cron automation, and safe bash expansion.",
        author = "SKOGAI",
        isCustomMod = false,
        arenaModifiers = ArenaModifiers(
            enemyCount = 4,
            enemySpeedMultiplier = 1.0f,
            playerFireRateMultiplier = 1.0f,
            shieldHp = 100,
            gravityWell = false,
            ricochetShots = false
        ),
        steps = listOf(
            Step.Choice(
                prompt = "Your aunt wants a backup of her photos every Monday at 09:00. Which cron line?",
                choices = listOf("0 9 * * 1", "9 0 * * 1", "0 9 1 * *", "* 9 * * MON"),
                answerIndex = 0,
                xp = 100
            ),
            Step.Choice(
                prompt = "Rename every .jpeg in this folder to .jpg. Pick the safe one-liner.",
                choices = listOf(
                    "rm *.jpeg",
                    "for f in *.jpeg; do mv -n \"\$f\" \"\${'$'}{f%.jpeg}.jpg\"; done",
                    "mv *.jpeg *.jpg",
                    "chmod +x *.jpeg"
                ),
                answerIndex = 1,
                xp = 150
            ),
            Step.Text(
                prompt = "Type the cron schedule for 07:30 every day.",
                regexPattern = "^30\\s+7\\s+\\*\\s+\\*\\s+\\*$",
                hint = "30 7 * * *",
                xp = 200
            )
        )
    )

    val questRouterRescue = Quest(
        id = "router-rescue",
        title = "Router rescue",
        cabinet = Cabinet.WIFI_WIZARDS,
        description = "Network congestion forensics and gateway IP diagnosis.",
        author = "SKOGAI",
        isCustomMod = false,
        arenaModifiers = ArenaModifiers(
            enemyCount = 5,
            enemySpeedMultiplier = 1.15f,
            playerFireRateMultiplier = 1.2f,
            shieldHp = 120,
            gravityWell = false,
            ricochetShots = true
        ),
        steps = listOf(
            Step.Choice(
                prompt = "The wifi drops every evening. Which command shows who is hogging the network?",
                choices = listOf("ping 8.8.8.8", "arp -a", "rm -rf /etc/network", "echo fast > /dev/wifi"),
                answerIndex = 1,
                xp = 120
            ),
            Step.Text(
                prompt = "Type the address most home routers answer on.",
                regexPattern = "^(https?://)?192\\.168\\.(0|1)\\.1/?$",
                hint = "192.168.1.1",
                xp = 180
            )
        )
    )

    val questHonkersBreach = Quest(
        id = "syndicate-breach",
        title = "Syndicate Breach: Port Knocking",
        cabinet = Cabinet.HONKERS_HACKERS,
        description = "Bypass firewall rules using sequenced packet SYN flags.",
        author = "SKOGAI",
        isCustomMod = false,
        arenaModifiers = ArenaModifiers(
            enemyCount = 6,
            enemySpeedMultiplier = 1.25f,
            playerFireRateMultiplier = 1.5f,
            shieldHp = 150,
            gravityWell = true,
            ricochetShots = true
        ),
        steps = listOf(
            Step.Choice(
                prompt = "Which tool sends custom TCP SYN packets to test firewall rules?",
                choices = listOf("nmap -sS target", "cat /etc/passwd", "kill -9 1", "chmod 777 /"),
                answerIndex = 0,
                xp = 150
            ),
            Step.Text(
                prompt = "Type the command to check listening sockets with socket statistics.",
                regexPattern = "^(sudo\\s+)?ss\\s+(-[a-zA-Z]+)?$",
                hint = "ss -tulpn",
                xp = 220
            )
        )
    )

    val allQuests: List<Quest> = listOf(
        questFirstBoot,
        questRouterRescue,
        questHonkersBreach
    )

    val defaultMutators: List<ModMutatorEntity> = listOf(
        ModMutatorEntity(
            id = "overclock_laser",
            title = "Cyber Overclock",
            description = "Boosts player blaster firing rate by +100% in all canvas arenas.",
            category = "COMBAT",
            scriptHook = "hook_fire_rate_boost",
            isEnabled = true,
            fireRateBonus = 1.0f,
            shieldBonus = 0,
            ricochetEnabled = false,
            revealHintPrefix = false,
            xpMultiplier = 1.0f
        ),
        ModMutatorEntity(
            id = "carbon_shield",
            title = "Reinforced Carbon Plating",
            description = "Increases ship shield buffer by +100 HP.",
            category = "DEFENSE",
            scriptHook = "hook_shield_hp_boost",
            isEnabled = false,
            fireRateBonus = 0f,
            shieldBonus = 100,
            ricochetEnabled = false,
            revealHintPrefix = false,
            xpMultiplier = 1.0f
        ),
        ModMutatorEntity(
            id = "prism_ricochet",
            title = "Prism Beam Reflection",
            description = "Player energy bolts bounce off viewport walls up to 2 times.",
            category = "AMMO",
            scriptHook = "hook_ricochet_shots",
            isEnabled = true,
            fireRateBonus = 0f,
            shieldBonus = 0,
            ricochetEnabled = true,
            revealHintPrefix = false,
            xpMultiplier = 1.0f
        ),
        ModMutatorEntity(
            id = "auto_decompile_hint",
            title = "Kernel Decompiler Hints",
            description = "Displays regex hints automatically for text contract steps.",
            category = "UTILITY",
            scriptHook = "hook_auto_hint_reveal",
            isEnabled = false,
            fireRateBonus = 0f,
            shieldBonus = 0,
            ricochetEnabled = false,
            revealHintPrefix = true,
            xpMultiplier = 1.0f
        ),
        ModMutatorEntity(
            id = "hyper_bounty_xp",
            title = "Hyper-Clock Bounty",
            description = "Multiplies all contract XP and shard awards by 1.5x.",
            category = "ECONOMY",
            scriptHook = "hook_xp_multiplier",
            isEnabled = false,
            fireRateBonus = 0f,
            shieldBonus = 0,
            ricochetEnabled = false,
            revealHintPrefix = false,
            xpMultiplier = 1.5f
        )
    )
}
