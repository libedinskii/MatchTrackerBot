package ru.matchtracker.util;

public class TeamNameNormalizer {

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }

        String v = value.trim().replaceAll("\\s+", " ").toLowerCase();

        return switch (v) {
            case "arsenal", "арсенал" -> "arsenal";
            case "chelsea", "челси" -> "chelsea";
            case "liverpool", "ливерпуль" -> "liverpool";
            case "manchester city", "манчестер сити" -> "manchester city";
            case "manchester united", "манчестер юнайтед" -> "manchester united";
            case "tottenham", "тоттенхэм" -> "tottenham";
            case "newcastle united", "ньюкасл юнайтед" -> "newcastle united";
            case "aston villa", "астон вилла" -> "aston villa";
            case "everton", "эвертон" -> "everton";
            case "brighton", "брайтон" -> "brighton";
            case "bournemouth", "борнмут" -> "bournemouth";
            case "west ham united", "west ham", "вест хэм юнайтед", "вест хэм" -> "west ham united";
            case "crystal palace", "кристал пэлас" -> "crystal palace";
            case "brentford", "брентфорд" -> "brentford";
            case "fulham", "фулхэм" -> "fulham";
            case "burnley", "бернли" -> "burnley";
            case "sunderland", "сандерленд" -> "sunderland";
            case "leeds", "лидс" -> "leeds";
            case "forest", "nottingham forest", "форест", "ноттингем форест" -> "forest";
            case "wolves", "wolverhampton", "вулверхэмптон", "вулвз" -> "wolves";

            case "psg", "псж" -> "psg";
            case "marseille", "марсель" -> "marseille";
            case "lyon", "лион" -> "lyon";
            case "monaco", "монако" -> "monaco";
            case "lille", "лоск", "losc" -> "lille";
            case "lens", "ланс" -> "lens";
            case "rennes", "ренн" -> "rennes";
            case "nice", "ницца" -> "nice";
            case "strasbourg", "страсбур" -> "strasbourg";
            case "lorient", "лорьян" -> "lorient";
            case "nantes", "нант" -> "nantes";
            case "brest", "брест" -> "brest";
            case "metz", "мец" -> "metz";
            case "angers", "анже" -> "angers";
            case "paris fc", "париж" -> "paris fc";
            case "auxerre", "осер" -> "auxerre";
            case "le havre", "гавр" -> "le havre";
            case "toulouse", "тулуза" -> "toulouse";

            case "inter", "интер" -> "inter";
            case "milan", "милан" -> "milan";
            case "napoli", "наполи" -> "napoli";
            case "juventus", "ювентус" -> "juventus";
            case "roma", "рома" -> "roma";
            case "lazio", "лацио" -> "lazio";
            case "atalanta", "аталанта" -> "atalanta";
            case "bologna", "болонья" -> "bologna";
            case "torino", "торино" -> "torino";
            case "udinese", "удинезе" -> "udinese";
            case "genoa", "дженоа" -> "genoa";
            case "parma", "парма" -> "parma";
            case "fiorentina", "фиорентина" -> "fiorentina";
            case "cagliari", "кальяри" -> "cagliari";
            case "verona", "верона" -> "verona";
            case "lecce", "лечче" -> "lecce";
            case "como", "комо" -> "como";
            case "sassuolo", "сассуоло" -> "sassuolo";
            case "cremonese", "кремонезе" -> "cremonese";
            case "pisa", "пиза" -> "pisa";

            case "barcelona", "барселона" -> "barcelona";
            case "real madrid", "реал мадрид" -> "real madrid";
            case "atletico madrid", "атлетико мадрид" -> "atletico madrid";
            case "villarreal", "вильярреал" -> "villarreal";
            case "real betis", "реал бетис" -> "real betis";
            case "celta", "сельта" -> "celta";
            case "real sociedad", "реал сосьедад" -> "real sociedad";
            case "getafe", "хетафе" -> "getafe";
            case "osasuna", "осасуна" -> "osasuna";
            case "espanyol", "эспаньол" -> "espanyol";
            case "girona", "жирона" -> "girona";
            case "athletic", "athletic club", "атлетик" -> "athletic";
            case "rayo vallecano", "райо вальекано" -> "rayo vallecano";
            case "valencia", "валенсия" -> "valencia";
            case "mallorca", "мальорка" -> "mallorca";
            case "sevilla", "севилья" -> "sevilla";
            case "alaves", "алавес" -> "alaves";
            case "elche", "эльче" -> "elche";
            case "levante", "леванте" -> "levante";
            case "real oviedo", "реал овьедо" -> "real oviedo";

            case "bayern", "bayern munich", "бавария" -> "bayern";
            case "borussia", "borussia dortmund", "боруссия" -> "borussia";
            case "rb leipzig", "рб лейпциг" -> "rb leipzig";
            case "stuttgart", "штутгарт" -> "stuttgart";
            case "hoffenheim", "хоффенхайм" -> "hoffenheim";
            case "bayer", "bayer leverkusen", "байер" -> "bayer";
            case "freiburg", "фрайбург" -> "freiburg";
            case "eintracht frankfurt", "айнтрахт франкфурт" -> "eintracht frankfurt";
            case "augsburg", "аугсбург" -> "augsburg";
            case "mainz 05", "майнц 05" -> "mainz 05";
            case "union", "union berlin", "унион" -> "union";
            case "koln", "köln", "кёльн" -> "koln";
            case "borussia monchengladbach", "borussia mönchengladbach", "боруссия менхенгладбах" -> "borussia monchengladbach";
            case "hamburg", "гамбург" -> "hamburg";
            case "werder", "вердер" -> "werder";
            case "st. pauli", "sankt-pauli", "санкт-паули" -> "st. pauli";
            case "wolfsburg", "вольфсбург" -> "wolfsburg";
            case "heidenheim", "хайденхайм" -> "heidenheim";

            default -> v;
        };
    }

    public static boolean sameTeam(String a, String b) {
        return normalize(a).equals(normalize(b));
    }
}