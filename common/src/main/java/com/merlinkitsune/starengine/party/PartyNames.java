package com.merlinkitsune.starengine.party;

import com.merlinkitsune.starengine.api.party.PartyApi.Team;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** One server-side name for all locales. Existing names and the name being rerolled are reserved. */
final class PartyNames {
    private PartyNames() {}

    // The first three are the requested setting names. The rest combine locations,
    // professions and motifs from the Star Party character and map guides.
    private static final List<String> TITLES = List.of(
            "三神教", "凰天会", "虹之镜", "隆兴饭店", "白泽神社", "联合城侦探社",
            "梦想号", "龙宫游乐团", "暗区商会", "森秋巡游团", "星引擎工坊", "金鳞会",
            "白昼调查局", "幽巷夜行社", "镜湖人偶馆", "赤羽剑道场", "月下调酒室", "绿洲商队",
            "樱花町事务所", "星辰观测所", "御魂庆典社", "幻境研究所", "青玉机巧坊", "天星魔法学院"
    );
    private static final List<String> BRANCHES = List.of(
            "晨星", "暮星", "流萤", "花火", "苍月", "赤羽", "白夜", "金霞", "飞雪", "浅夏", "长风", "星雨");

    static String draw(Collection<Team> teams) {
        Set<String> reserved = new HashSet<>();
        for (Team team : teams) reserved.add(team.title().toLowerCase(Locale.ROOT));
        var random = ThreadLocalRandom.current();
        int start = random.nextInt(TITLES.size());
        int branch = random.nextInt(BRANCHES.size());
        // Walk without replacement, then give larger servers named and numbered branches.
        // Of N+1 distinct candidates at least one is free in a world with N teams.
        for (int i = 0; i <= reserved.size(); i++) {
            String title = TITLES.get((start + i) % TITLES.size());
            int tier = i / TITLES.size();
            if (tier > 0) {
                String suffix = tier <= BRANCHES.size() ? BRANCHES.get((branch + tier - 1) % BRANCHES.size())
                        : Integer.toString(tier - BRANCHES.size());
                title += "·" + suffix;
            }
            if (!reserved.contains(title.toLowerCase(Locale.ROOT))) return title;
        }
        throw new IllegalStateException("Name pool invariant violated");
    }
}
