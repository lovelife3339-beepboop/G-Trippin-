package com.example.astro

/**
 * Curated global gazetteer of small towns and urban suburbs for granular
 * astrocartography zooming, micro-relocation scouting, and Local Space lines.
 */
object WorldSettlementsCatalog {

    val townsAndSuburbs: List<CityLocation> = listOf(
        // North America — Suburbs & Neighborhood Districts
        CityLocation("Williamsburg", "USA", 40.7081, -73.9571, "Markets", "Brooklyn creative waterfront, indie design & cafes", SettlementTier.SUBURB, "New York"),
        CityLocation("Hoboken", "USA", 40.7440, -74.0324, "Shores", "Hudson riverfront promenade & Manhattan skyline views", SettlementTier.SUBURB, "New York"),
        CityLocation("Montclair", "USA", 40.8259, -74.2090, "Valleys", "Leafy hilltop arts town & boutique transit village", SettlementTier.SUBURB, "New York"),
        CityLocation("Santa Monica", "USA", 34.0195, -118.4912, "Shores", "Pacific pier breeze, coastal bike paths & wellness hubs", SettlementTier.SUBURB, "Los Angeles"),
        CityLocation("Pasadena", "USA", 34.1478, -118.1445, "Valleys", "Foothill craftsman avenues, astrophysics & botanical calm", SettlementTier.SUBURB, "Los Angeles"),
        CityLocation("Silver Lake", "USA", 34.0869, -118.2702, "Kitchens", "Hilly creative enclave, indie recording studios & espresso", SettlementTier.SUBURB, "Los Angeles"),
        CityLocation("Sausalito", "USA", 37.8591, -122.4853, "Shores", "Bayfront houseboats, sunlit marina & hillside artists", SettlementTier.SUBURB, "San Francisco"),
        CityLocation("Berkeley", "USA", 37.8715, -122.2730, "Kitchens", "Academic innovation, botanical hills & culinary activism", SettlementTier.SUBURB, "San Francisco"),
        CityLocation("Cambridge", "USA", 42.3736, -71.1097, "Markets", "Charles River bookstores, ivy research & scholarly squares", SettlementTier.SUBURB, "Boston"),
        CityLocation("Evanston", "USA", 42.0451, -87.6877, "Shores", "Lake Michigan shoreline, historic mansions & quiet beaches", SettlementTier.SUBURB, "Chicago"),
        CityLocation("Coral Gables", "USA", 25.7215, -80.2684, "Valleys", "Banyan-canopied boulevards, Mediterranean plazas & serenity", SettlementTier.SUBURB, "Miami"),
        CityLocation("North Vancouver", "Canada", 49.3200, -123.0724, "Mountains", "Temperate cedar suspension trails & harbor ferry access", SettlementTier.SUBURB, "Vancouver"),
        CityLocation("Coyoacán", "Mexico", 19.3467, -99.1618, "Caves", "Cobblestone colonial squares, Frida heritage & quiet courtyards", SettlementTier.SUBURB, "Mexico City"),
        CityLocation("Palermo Soho", "Argentina", -34.5875, -58.4310, "Markets", "Jacaranda tree lanes, indie ateliers & late-night bistros", SettlementTier.SUBURB, "Buenos Aires"),

        // North America — Small Towns
        CityLocation("Sedona", "USA", 34.8697, -111.7610, "Mountains", "Red rock sandstone vortexes, stargazing & mystic trails", SettlementTier.SMALL_TOWN),
        CityLocation("Ojai", "USA", 34.4480, -119.2429, "Valleys", "East-west citrus valley, pink sunset moments & retreats", SettlementTier.SMALL_TOWN),
        CityLocation("Carmel-by-the-Sea", "USA", 36.5552, -121.9233, "Shores", "Cypress coves, storybook cottages & quiet coastal galleries", SettlementTier.SMALL_TOWN),
        CityLocation("Taos", "USA", 36.4072, -105.5731, "Mountains", "High desert mesa light, adobe studios & ancient pueblos", SettlementTier.SMALL_TOWN),
        CityLocation("Marfa", "USA", 30.3095, -104.0206, "Caves", "Minimalist desert art enclave under vast starry skies", SettlementTier.SMALL_TOWN),
        CityLocation("Asheville", "USA", 35.5951, -82.5515, "Mountains", "Blue Ridge folk crafts, misty peaks & vibrant makers", SettlementTier.SMALL_TOWN),
        CityLocation("Jackson", "USA", 32.2988, -90.1848, "Valleys", "Mississippi capital soul, historic blues heritage & Pearl River basin", SettlementTier.SMALL_TOWN),
        CityLocation("Woodstock", "USA", 42.0409, -74.1182, "Valleys", "Catskill mountain music colony, forest creeks & studios", SettlementTier.SMALL_TOWN),
        CityLocation("Burlington", "USA", 44.4759, -73.2121, "Shores", "Lake Champlain sails, crisp green mountain air & co-ops", SettlementTier.SMALL_TOWN),
        CityLocation("Tofino", "Canada", 49.1530, -125.9066, "Shores", "Wild Pacific storm watching, ancient cedar surf beaches", SettlementTier.SMALL_TOWN),
        CityLocation("Banff", "Canada", 51.1784, -115.5708, "Mountains", "Turquoise glacial lakes & towering limestone Rockies", SettlementTier.SMALL_TOWN),

        // Europe — Suburbs & Small Towns
        CityLocation("Greenwich", "UK", 51.4826, -0.0077, "Markets", "Prime Meridian zero-longitude observatory & Thames parklands", SettlementTier.SUBURB, "London"),
        CityLocation("Richmond", "UK", 51.4613, -0.3037, "Valleys", "Riverside Thames meadows, royal deer park & georgian tea", SettlementTier.SUBURB, "London"),
        CityLocation("Montmartre", "France", 48.8867, 2.3431, "Mountains", "White basilica hilltop, painters' staircases & skyline vistas", SettlementTier.SUBURB, "Paris"),
        CityLocation("Gràcia", "Spain", 41.4036, 2.1561, "Markets", "Intimate sunlit Catalan plazas, craft workshops & balconies", SettlementTier.SUBURB, "Barcelona"),
        CityLocation("Cascais", "Portugal", 38.6979, -9.4215, "Shores", "Golden Atlantic coves, marble promenades & sunlit sails", SettlementTier.SUBURB, "Lisbon"),
        CityLocation("Sintra", "Portugal", 38.7974, -9.3906, "Caves", "Misty enchanted pine palaces, Atlantic cliffs & ancient groves", SettlementTier.SMALL_TOWN, "Lisbon"),
        CityLocation("Chamonix", "France", 45.9237, 6.8694, "Mountains", "Mont Blanc alpine spires, crisp glacier winds & high focus", SettlementTier.SMALL_TOWN),
        CityLocation("Annecy", "France", 45.8992, 6.1294, "Shores", "Emerald alpine lake canals & pastel Savoyard old town", SettlementTier.SMALL_TOWN),
        CityLocation("Positano", "Italy", 40.6281, 14.4850, "Shores", "Vertical cliffside villas tumbling down to turquoise seas", SettlementTier.SMALL_TOWN),
        CityLocation("Taormina", "Italy", 37.8516, 15.2853, "Mountains", "Ionian terrace overlooking Mount Etna & ancient amphitheatre", SettlementTier.SMALL_TOWN),
        CityLocation("Siena", "Italy", 43.3188, 11.3308, "Valleys", "Brick medieval shell piazza & sunlit Tuscan vineyards", SettlementTier.SMALL_TOWN),
        CityLocation("Ronda", "Spain", 36.7462, -5.1612, "Mountains", "Dramatic stone gorge bridge suspended over Andalusian hills", SettlementTier.SMALL_TOWN),
        CityLocation("Zermatt", "Switzerland", 46.0207, 7.7491, "Mountains", "Car-free alpine village framed by Matterhorn clarity", SettlementTier.SMALL_TOWN),
        CityLocation("Ghent", "Belgium", 51.0543, 3.7174, "Kitchens", "Medieval guildhall canals, botanical studios & quiet charm", SettlementTier.SMALL_TOWN),
        CityLocation("Galway", "Ireland", 53.2707, -9.0568, "Shores", "Atlantic coastal bay, traditional acoustic sessions & rain poetry", SettlementTier.SMALL_TOWN),
        CityLocation("Bergen", "Norway", 60.3913, 5.3221, "Shores", "Seven-mountain fjord harbor & painted timber wharves", SettlementTier.SMALL_TOWN),

        // Asia, Africa & Oceania — Suburbs & Small Towns
        CityLocation("Kichijoji", "Japan", 35.7032, 139.5796, "Valleys", "Inokashira pond swans, jazz kissa cafes & tree-lined lanes", SettlementTier.SUBURB, "Tokyo"),
        CityLocation("Kamakura", "Japan", 35.3192, 139.5467, "Shores", "Surf beaches, forest bamboo shrines & historic coastal quiet", SettlementTier.SUBURB, "Tokyo"),
        CityLocation("Uji", "Japan", 34.8893, 135.8077, "Caves", "Matcha tea river mist, tranquil moss temples & ceramic kilns", SettlementTier.SUBURB, "Kyoto"),
        CityLocation("Naoshima", "Japan", 34.4597, 133.9956, "Shores", "Seto Inland Sea island museums, architecture & serene tides", SettlementTier.SMALL_TOWN),
        CityLocation("Takayama", "Japan", 36.1461, 137.2522, "Mountains", "Preserved Edo cedar joinery & Japanese Alps morning markets", SettlementTier.SMALL_TOWN),
        CityLocation("Seongsu-dong", "South Korea", 37.5446, 127.0560, "Kitchens", "Seoul's artisan loft district beside Seoul Forest parklands", SettlementTier.SUBURB, "Seoul"),
        CityLocation("Uluwatu", "Indonesia", -8.8291, 115.0849, "Shores", "Limestone cliff surf swells & golden Indian Ocean horizons", SettlementTier.SMALL_TOWN, "Bali"),
        CityLocation("Pokhara", "Nepal", 28.2096, 83.9856, "Shores", "Phewa Lake reflections beneath the Annapurna Himalayan wall", SettlementTier.SMALL_TOWN),
        CityLocation("Luang Prabang", "Laos", 19.8833, 102.1347, "Valleys", "Mekong peninsula monks at dawn & saffron frangipani lanes", SettlementTier.SMALL_TOWN),
        CityLocation("Pai", "Thailand", 19.3582, 98.4405, "Valleys", "Misty Mae Hong Son mountain basin, hot springs & creatives", SettlementTier.SMALL_TOWN),
        CityLocation("Chefchaouen", "Morocco", 35.1688, -5.2636, "Mountains", "Blue-washed Rif mountain medina & quiet tiled fountains", SettlementTier.SMALL_TOWN),
        CityLocation("Constantia", "South Africa", -34.0315, 18.4192, "Valleys", "Ancient oak-shaded vineyards nestled below Table Mountain", SettlementTier.SUBURB, "Cape Town"),
        CityLocation("Bondi Beach", "Australia", -33.8915, 151.2767, "Shores", "Dawn ocean pools, sandstone coastal cliffs & surf vitality", SettlementTier.SUBURB, "Sydney"),
        CityLocation("Byron Bay", "Australia", -28.6474, 153.6020, "Shores", "Lighthouse point at easternmost Australia & mindful surf towns", SettlementTier.SMALL_TOWN),
        CityLocation("Queenstown", "New Zealand", -45.0312, 168.6626, "Mountains", "Glacial Lake Wakatipu & jagged Remarkables alpine peaks", SettlementTier.SMALL_TOWN),
        CityLocation("Matera", "Italy", 40.6664, 16.6043, "Caves", "Ancient stone sassi dwellings, sheltered courtyards & quiet sunset steps", SettlementTier.SMALL_TOWN),
        CityLocation("Savannah", "USA", 32.0809, -81.0912, "Caves", "Live-oak shaded historic squares, tucked-away garden alleys & slow charm", SettlementTier.SMALL_TOWN),
        CityLocation("Salzburg", "Austria", 47.8095, 13.0550, "Caves", "Tucked-in Baroque stone lanes, acoustic halls & sheltered alpine foothills", SettlementTier.SMALL_TOWN),
        CityLocation("Oaxaca", "Mexico", 17.0732, -96.7266, "Kitchens", "Open-fire culinary craft, mezcal courtyards, textile studios & makers", SettlementTier.SMALL_TOWN),
        CityLocation("Bologna", "Italy", 44.4949, 11.3426, "Kitchens", "Covered brick porticoes, legendary food markets & university studio buzz", SettlementTier.SMALL_TOWN),
        CityLocation("Portland", "USA", 45.5152, -122.6784, "Kitchens", "Indie coffee roasters, food carts, maker workshops & leafy neighborhoods", SettlementTier.SMALL_TOWN)
    )
}
