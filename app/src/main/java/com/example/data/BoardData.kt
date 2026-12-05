package com.example.data

import com.example.model.*

private data class PropertySpec(
    val name: String,
    val shortName: String,
    val group: ColorGroup,
    val price: Int,
    val houseCost: Int,
    val rents: List<Int>
)

private fun citySpec(
    name: String,
    shortName: String,
    group: ColorGroup,
    price: Int,
    houseCost: Int
): PropertySpec {
    val base = (price / 10).coerceAtLeast(4)
    val rents = listOf(
        base,
        base * 5,
        base * 14,
        base * 34,
        base * 48,
        base * 62
    )
    return PropertySpec(name, shortName, group, price, houseCost, rents)
}

object BoardData {

    fun createBoard(theme: BoardTheme): List<BoardTile> = when (theme) {
        BoardTheme.CLASSIC_40 -> createInitialBoard()
        BoardTheme.CARIBE_60 -> createCaribe60Board()
        BoardTheme.VENEZUELA_80 -> createVenezuela80Board()
        BoardTheme.ANDES_LLANOS_100 -> createAndesLlanos100Board()
        BoardTheme.PETROLERO_120 -> createPetrolero120Board()
        BoardTheme.MEGA_150 -> createMega150Board()
    }

    fun createInitialBoard(): List<BoardTile> = listOf(
        BoardTile(0, "Salida", "SALIDA", TileType.GO),
        BoardTile(1, "Tucupita", "Tucupita", TileType.PROPERTY, ColorGroup.BROWN, 60, 50, listOf(2, 10, 30, 90, 160, 250)),
        BoardTile(2, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
        BoardTile(3, "San Fernando de Apure", "San Fernando", TileType.PROPERTY, ColorGroup.BROWN, 60, 50, listOf(4, 20, 60, 180, 320, 450)),
        BoardTile(4, "Alcabala Capital", "Alc. 200", TileType.TAX, taxAmount = 200),
        BoardTile(5, "Metro de Valencia", "M. Valencia", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
        BoardTile(6, "Barinas", "Barinas", TileType.PROPERTY, ColorGroup.LIGHT_BLUE, 100, 50, listOf(6, 30, 90, 270, 400, 550)),
        BoardTile(7, "Suerte", "Suerte", TileType.CHANCE),
        BoardTile(8, "Guanare", "Guanare", TileType.PROPERTY, ColorGroup.LIGHT_BLUE, 100, 50, listOf(6, 30, 90, 270, 400, 550)),
        BoardTile(9, "Trujillo", "Trujillo", TileType.PROPERTY, ColorGroup.LIGHT_BLUE, 120, 50, listOf(8, 40, 100, 300, 450, 600)),

        BoardTile(10, "El Helicoide / De Visita", "HELICOIDE", TileType.JAIL),
        BoardTile(11, "Cumaná", "Cumaná", TileType.PROPERTY, ColorGroup.PINK, 140, 100, listOf(10, 50, 150, 450, 625, 750)),
        BoardTile(12, "Corpoelec", "Corpoelec", TileType.UTILITY, ColorGroup.UTILITY, 150),
        BoardTile(13, "Maturín", "Maturín", TileType.PROPERTY, ColorGroup.PINK, 140, 100, listOf(10, 50, 150, 450, 625, 750)),
        BoardTile(14, "Barcelona", "Barcelona", TileType.PROPERTY, ColorGroup.PINK, 160, 100, listOf(12, 60, 180, 500, 700, 900)),
        BoardTile(15, "Metro de Caracas", "M. Caracas", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
        BoardTile(16, "Coro", "Coro", TileType.PROPERTY, ColorGroup.ORANGE, 180, 100, listOf(14, 70, 200, 550, 750, 950)),
        BoardTile(17, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
        BoardTile(18, "Mérida", "Mérida", TileType.PROPERTY, ColorGroup.ORANGE, 180, 100, listOf(14, 70, 200, 550, 750, 950)),
        BoardTile(19, "San Cristóbal", "S. Cristóbal", TileType.PROPERTY, ColorGroup.ORANGE, 200, 100, listOf(16, 80, 220, 600, 800, 1000)),

        BoardTile(20, "Parking Gratuito", "PARKING", TileType.FREE_PARKING),
        BoardTile(21, "Puerto Ordaz", "Pto. Ordaz", TileType.PROPERTY, ColorGroup.RED, 220, 150, listOf(18, 90, 250, 700, 875, 1050)),
        BoardTile(22, "Suerte", "Suerte", TileType.CHANCE),
        BoardTile(23, "Puerto Cabello", "Pto. Cabello", TileType.PROPERTY, ColorGroup.RED, 220, 150, listOf(18, 90, 250, 700, 875, 1050)),
        BoardTile(24, "Maracay", "Maracay", TileType.PROPERTY, ColorGroup.RED, 240, 150, listOf(20, 100, 300, 750, 925, 1100)),
        BoardTile(25, "Metro de Maracaibo", "M. Maracaibo", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
        BoardTile(26, "Barquisimeto", "Barquisimeto", TileType.PROPERTY, ColorGroup.YELLOW, 260, 150, listOf(22, 110, 330, 800, 975, 1150)),
        BoardTile(27, "Canaima", "Canaima", TileType.PROPERTY, ColorGroup.YELLOW, 260, 150, listOf(22, 110, 330, 800, 975, 1150)),
        BoardTile(28, "Hidrocentro", "Hidrocentro", TileType.UTILITY, ColorGroup.UTILITY, 150),
        BoardTile(29, "Maracaibo", "Maracaibo", TileType.PROPERTY, ColorGroup.YELLOW, 280, 150, listOf(24, 120, 360, 850, 1025, 1200)),

        BoardTile(30, "GNB", "GNB", TileType.GO_TO_JAIL),
        BoardTile(31, "Lechería", "Lechería", TileType.PROPERTY, ColorGroup.GREEN, 300, 200, listOf(26, 130, 390, 900, 1100, 1275)),
        BoardTile(32, "Isla de Margarita", "Margarita", TileType.PROPERTY, ColorGroup.GREEN, 300, 200, listOf(26, 130, 390, 900, 1100, 1275)),
        BoardTile(33, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
        BoardTile(34, "Los Roques", "Los Roques", TileType.PROPERTY, ColorGroup.GREEN, 320, 200, listOf(28, 150, 450, 1000, 1200, 1400)),
        BoardTile(35, "Tren de Aragua", "Tren Aragua", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
        BoardTile(36, "Suerte", "Suerte", TileType.CHANCE),
        BoardTile(37, "Caracas", "Caracas", TileType.PROPERTY, ColorGroup.DARK_BLUE, 350, 200, listOf(35, 175, 500, 1100, 1300, 1500)),
        BoardTile(38, "Alcabala de Lujo", "Alc. 100", TileType.TAX, taxAmount = 100),
        BoardTile(39, "Valencia", "Valencia", TileType.PROPERTY, ColorGroup.DARK_BLUE, 400, 200, listOf(50, 200, 600, 1400, 1700, 2000))
    )

    /**
     * Segundo tablero (80 casillas): Temática "Ruta de Ciudades de Venezuela".
     * Todas las propiedades comprables (TileType.PROPERTY) son exclusivamente ciudades venezolanas,
     * incluyendo obligatoriamente a Anaco.
     */
    fun createVenezuela80Board(): List<BoardTile> {
        val specials = mapOf(
            0 to BoardTile(0, "Salida", "SALIDA", TileType.GO),
            2 to BoardTile(2, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            6 to BoardTile(6, "Alcabala Oriental", "Alc. 150", TileType.TAX, taxAmount = 150),
            10 to BoardTile(10, "Metro de Caracas", "M. Caracas", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            13 to BoardTile(13, "Suerte", "Suerte", TileType.CHANCE),
            16 to BoardTile(16, "Corpoelec", "Corpoelec", TileType.UTILITY, ColorGroup.UTILITY, 150),
            18 to BoardTile(18, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),

            20 to BoardTile(20, "El Helicoide / De Visita", "HELICOIDE", TileType.JAIL),
            23 to BoardTile(23, "Suerte", "Suerte", TileType.CHANCE),
            26 to BoardTile(26, "Alcabala del Llano", "Alc. 200", TileType.TAX, taxAmount = 200),
            30 to BoardTile(30, "Metro de Valencia", "M. Valencia", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            33 to BoardTile(33, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            37 to BoardTile(37, "Suerte", "Suerte", TileType.CHANCE),

            40 to BoardTile(40, "Parking Gratuito", "PARKING", TileType.FREE_PARKING),
            44 to BoardTile(44, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            48 to BoardTile(48, "Alcabala Central", "Alc. 180", TileType.TAX, taxAmount = 180),
            50 to BoardTile(50, "Metro de Maracaibo", "M. Maracaibo", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            54 to BoardTile(54, "Hidrocentro", "Hidrocentro", TileType.UTILITY, ColorGroup.UTILITY, 150),
            57 to BoardTile(57, "Suerte", "Suerte", TileType.CHANCE),

            60 to BoardTile(60, "GNB", "GNB", TileType.GO_TO_JAIL),
            63 to BoardTile(63, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            67 to BoardTile(67, "Suerte", "Suerte", TileType.CHANCE),
            70 to BoardTile(70, "Tren de Aragua", "Tren Aragua", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            73 to BoardTile(73, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            76 to BoardTile(76, "Suerte", "Suerte", TileType.CHANCE),
            78 to BoardTile(78, "Alcabala Occidental", "Alc. 120", TileType.TAX, taxAmount = 120)
        )

        // 54 ciudades venezolanas (18 grupos de 3 ciudades cada uno), con Anaco obligatorio
        val venezuelanCities = listOf(
            // Grupo 1 - Delta & Oriente Norte
            citySpec("Tucupita", "Tucupita", ColorGroup.BROWN, 60, 50),
            citySpec("Güiria", "Güiria", ColorGroup.BROWN, 65, 50),
            citySpec("Carúpano", "Carúpano", ColorGroup.BROWN, 70, 50),
            // Grupo 2 - Sucre & Monagas
            citySpec("Cumaná", "Cumaná", ColorGroup.LIGHT_BLUE, 85, 50),
            citySpec("Maturín", "Maturín", ColorGroup.LIGHT_BLUE, 95, 50),
            citySpec("Punta de Mata", "Pta. Mata", ColorGroup.LIGHT_BLUE, 100, 50),
            // Grupo 3 - Meseta de Guanipa & Anaco
            citySpec("Anaco", "Anaco", ColorGroup.PINK, 115, 75),
            citySpec("Cantaura", "Cantaura", ColorGroup.PINK, 120, 75),
            citySpec("El Tigre", "El Tigre", ColorGroup.PINK, 125, 75),
            // Grupo 4 - Área Metropolitana Oriental
            citySpec("Barcelona", "Barcelona", ColorGroup.ORANGE, 140, 100),
            citySpec("Puerto La Cruz", "Pto. Cruz", ColorGroup.ORANGE, 145, 100),
            citySpec("Lechería", "Lechería", ColorGroup.ORANGE, 155, 100),
            // Grupo 5 - Bolívar Industrial
            citySpec("Ciudad Bolívar", "Cd. Bolívar", ColorGroup.RED, 165, 100),
            citySpec("Puerto Ordaz", "Pto. Ordaz", ColorGroup.RED, 175, 100),
            citySpec("Upata", "Upata", ColorGroup.RED, 180, 100),
            // Grupo 6 - Sur y Orinoco
            citySpec("San Félix", "San Félix", ColorGroup.YELLOW, 190, 100),
            citySpec("Caicara del Orinoco", "Caicara", ColorGroup.YELLOW, 195, 100),
            citySpec("Santa Elena de Uairén", "Sta. Elena", ColorGroup.YELLOW, 205, 100),
            // Grupo 7 - Nueva Esparta
            citySpec("La Asunción", "Asunción", ColorGroup.GREEN, 215, 125),
            citySpec("Juan Griego", "Juan Griego", ColorGroup.GREEN, 220, 125),
            citySpec("Porlamar", "Porlamar", ColorGroup.GREEN, 230, 125),
            // Grupo 8 - Apure
            citySpec("San Fernando de Apure", "San Fernando", ColorGroup.DARK_BLUE, 240, 125),
            citySpec("Guasdualito", "Guasdualito", ColorGroup.DARK_BLUE, 245, 125),
            citySpec("Achaguas", "Achaguas", ColorGroup.DARK_BLUE, 250, 125),
            // Grupo 9 - Guárico
            citySpec("Calabozo", "Calabozo", ColorGroup.TEAL, 260, 150),
            citySpec("Valle de la Pascua", "V. Pascua", ColorGroup.TEAL, 265, 150),
            citySpec("San Juan de los Morros", "San Juan", ColorGroup.TEAL, 275, 150),
            // Grupo 10 - Llanos Centrales y Cojedes
            citySpec("Zaraza", "Zaraza", ColorGroup.AMBER, 285, 150),
            citySpec("Altagracia de Orituco", "Altagracia", ColorGroup.AMBER, 290, 150),
            citySpec("San Carlos", "San Carlos", ColorGroup.AMBER, 300, 150),
            // Grupo 11 - Aragua
            citySpec("La Victoria", "Victoria", ColorGroup.CORAL, 310, 150),
            citySpec("Turmero", "Turmero", ColorGroup.CORAL, 315, 150),
            citySpec("Maracay", "Maracay", ColorGroup.CORAL, 325, 150),
            // Grupo 12 - Carabobo
            citySpec("Puerto Cabello", "Pto. Cabello", ColorGroup.INDIGO, 335, 175),
            citySpec("Naguanagua", "Naguanagua", ColorGroup.INDIGO, 340, 175),
            citySpec("Valencia", "Valencia", ColorGroup.INDIGO, 355, 175),
            // Grupo 13 - Yaracuy y Lara
            citySpec("San Felipe", "San Felipe", ColorGroup.LIME, 365, 175),
            citySpec("Cabudare", "Cabudare", ColorGroup.LIME, 370, 175),
            citySpec("Barquisimeto", "Barquisimeto", ColorGroup.LIME, 385, 175),
            // Grupo 14 - Centroccidente & Falcón
            citySpec("Carora", "Carora", ColorGroup.CRIMSON, 395, 200),
            citySpec("Coro", "Coro", ColorGroup.CRIMSON, 405, 200),
            citySpec("Punto Fijo", "Punto Fijo", ColorGroup.CRIMSON, 415, 200),
            // Grupo 15 - Portuguesa & Barinas
            citySpec("Acarigua", "Acarigua", ColorGroup.TURQUOISE, 425, 200),
            citySpec("Guanare", "Guanare", ColorGroup.TURQUOISE, 435, 200),
            citySpec("Barinas", "Barinas", ColorGroup.TURQUOISE, 445, 200),
            // Grupo 16 - Los Andes Norte
            citySpec("Trujillo", "Trujillo", ColorGroup.PLUM, 455, 225),
            citySpec("Valera", "Valera", ColorGroup.PLUM, 465, 225),
            citySpec("Boconó", "Boconó", ColorGroup.PLUM, 475, 225),
            // Grupo 17 - Cordillera Andina
            citySpec("Mérida", "Mérida", ColorGroup.OCHRE, 490, 225),
            citySpec("El Vigía", "El Vigía", ColorGroup.OCHRE, 500, 225),
            citySpec("San Cristóbal", "S. Cristóbal", ColorGroup.OCHRE, 515, 225),
            // Grupo 18 - Lago y Metrópoli Capital
            citySpec("Maracaibo", "Maracaibo", ColorGroup.EMERALD, 540, 250),
            citySpec("La Guaira", "La Guaira", ColorGroup.EMERALD, 560, 250),
            citySpec("Caracas", "Caracas", ColorGroup.EMERALD, 600, 250)
        )

        return assembleBoard(totalTiles = 80, specials = specials, properties = venezuelanCities)
    }

    /**
     * Tercer tablero (150 casillas): Temática "Mega Circuito Petrolero, Turístico y Monumental".
     * Incluye obligatoriamente a Anaco junto con parques nacionales, puertos, zonas petroleras,
     * bulevares y destinos emblemáticos de todo el país.
     */
    fun createMega150Board(): List<BoardTile> {
        val specials = mapOf(
            0 to BoardTile(0, "Salida", "SALIDA", TileType.GO),
            4 to BoardTile(4, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            8 to BoardTile(8, "Alcabala de Oriente", "Alc. 150", TileType.TAX, taxAmount = 150),
            12 to BoardTile(12, "Metro de Caracas", "M. Caracas", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            16 to BoardTile(16, "Suerte", "Suerte", TileType.CHANCE),
            20 to BoardTile(20, "Corpoelec", "Corpoelec", TileType.UTILITY, ColorGroup.UTILITY, 150),
            24 to BoardTile(24, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            28 to BoardTile(28, "Alcabala Petrolera", "Alc. 200", TileType.TAX, taxAmount = 200),
            32 to BoardTile(32, "Suerte", "Suerte", TileType.CHANCE),
            35 to BoardTile(35, "Metro de Valencia", "M. Valencia", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),

            38 to BoardTile(38, "El Helicoide / De Visita", "HELICOIDE", TileType.JAIL),
            42 to BoardTile(42, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            46 to BoardTile(46, "Alcabala del Orinoco", "Alc. 180", TileType.TAX, taxAmount = 180),
            50 to BoardTile(50, "Suerte", "Suerte", TileType.CHANCE),
            54 to BoardTile(54, "Hidrocentro", "Hidrocentro", TileType.UTILITY, ColorGroup.UTILITY, 150),
            58 to BoardTile(58, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            62 to BoardTile(62, "Metro de Maracaibo", "M. Maracaibo", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            66 to BoardTile(66, "Alcabala Turística", "Alc. 160", TileType.TAX, taxAmount = 160),
            70 to BoardTile(70, "Suerte", "Suerte", TileType.CHANCE),
            73 to BoardTile(73, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),

            75 to BoardTile(75, "Parking Gratuito", "PARKING", TileType.FREE_PARKING),
            79 to BoardTile(79, "Suerte", "Suerte", TileType.CHANCE),
            83 to BoardTile(83, "Cantv", "Cantv", TileType.UTILITY, ColorGroup.UTILITY, 150),
            87 to BoardTile(87, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            91 to BoardTile(91, "Tren de Aragua", "Tren Aragua", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            95 to BoardTile(95, "Alcabala Andina", "Alc. 140", TileType.TAX, taxAmount = 140),
            99 to BoardTile(99, "Suerte", "Suerte", TileType.CHANCE),
            103 to BoardTile(103, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            107 to BoardTile(107, "Alcabala Portuaria", "Alc. 180", TileType.TAX, taxAmount = 180),
            110 to BoardTile(110, "Metro Los Teques", "M. Teques", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),

            113 to BoardTile(113, "GNB", "GNB", TileType.GO_TO_JAIL),
            117 to BoardTile(117, "Suerte", "Suerte", TileType.CHANCE),
            121 to BoardTile(121, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            125 to BoardTile(125, "Pdvsa Gas", "Pdvsa Gas", TileType.UTILITY, ColorGroup.UTILITY, 150),
            129 to BoardTile(129, "Alcabala de Frontera", "Alc. 220", TileType.TAX, taxAmount = 220),
            133 to BoardTile(133, "Teleférico Warairarepano", "Teleférico", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            137 to BoardTile(137, "Suerte", "Suerte", TileType.CHANCE),
            141 to BoardTile(141, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            144 to BoardTile(144, "Suerte", "Suerte", TileType.CHANCE),
            146 to BoardTile(146, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            147 to BoardTile(147, "Suerte", "Suerte", TileType.CHANCE),
            148 to BoardTile(148, "Alcabala Metropolitana", "Alc. 250", TileType.TAX, taxAmount = 250)
        )

        // 108 propiedades temáticas en 36 grupos de 3 casillas
        val megaProperties = listOf(
            // 1. Delta & Manglares
            citySpec("Caño Manamo", "C. Manamo", ColorGroup.BROWN, 60, 50),
            citySpec("Delta del Orinoco", "Delta Orin.", ColorGroup.BROWN, 65, 50),
            citySpec("Boca de Uracoa", "Uracoa", ColorGroup.BROWN, 70, 50),
            // 2. Península de Paria
            citySpec("Playa Medina", "P. Medina", ColorGroup.LIGHT_BLUE, 80, 50),
            citySpec("Río Caribe", "Río Caribe", ColorGroup.LIGHT_BLUE, 85, 50),
            citySpec("Parque Península de Paria", "Paria", ColorGroup.LIGHT_BLUE, 90, 50),
            // 3. Mochima & Costas de Sucre
            citySpec("Bahía de Mochima", "Mochima", ColorGroup.PINK, 100, 50),
            citySpec("Castillo San Antonio", "San Antonio", ColorGroup.PINK, 105, 50),
            citySpec("Playa Colorada", "P. Colorada", ColorGroup.PINK, 110, 50),
            // 4. Faja Gasífera Anaco (Obligatorio)
            citySpec("Anaco", "Anaco", ColorGroup.ORANGE, 120, 75),
            citySpec("Campo Santa Rosa", "Sta. Rosa", ColorGroup.ORANGE, 125, 75),
            citySpec("San Joaquín de Anaco", "S. Joaquín", ColorGroup.ORANGE, 130, 75),
            // 5. Meseta Petrolera Sur de Anzoátegui
            citySpec("Campo El Tigre", "El Tigre", ColorGroup.RED, 140, 75),
            citySpec("Faja del Orinoco", "Faja Orin.", ColorGroup.RED, 145, 75),
            citySpec("San Tomé", "San Tomé", ColorGroup.RED, 155, 75),
            // 6. Complejo Costero Oriente
            citySpec("Complejo José", "C. José", ColorGroup.YELLOW, 165, 100),
            citySpec("Boulevard El Morro", "El Morro", ColorGroup.YELLOW, 170, 100),
            citySpec("Paseo Colón Pto. La Cruz", "Paseo Colón", ColorGroup.YELLOW, 180, 100),
            // 7. Monagas & Guácharo
            citySpec("Cueva del Guácharo", "Guácharo", ColorGroup.GREEN, 190, 100),
            citySpec("Caripe del Guácharo", "Caripe", ColorGroup.GREEN, 195, 100),
            citySpec("Campo El Furrial", "El Furrial", ColorGroup.GREEN, 205, 100),
            // 8. Islas Caribes Orientales
            citySpec("Isla La Tortuga", "La Tortuga", ColorGroup.DARK_BLUE, 215, 100),
            citySpec("Archipiélago Los Frailes", "Los Frailes", ColorGroup.DARK_BLUE, 220, 100),
            citySpec("Isla de Coche", "Coche", ColorGroup.DARK_BLUE, 230, 100),
            // 9. Perla del Caribe (Margarita)
            citySpec("Playa El Agua", "P. El Agua", ColorGroup.TEAL, 240, 125),
            citySpec("La Restinga", "Restinga", ColorGroup.TEAL, 245, 125),
            citySpec("Castillo Pampatar", "Pampatar", ColorGroup.TEAL, 255, 125),
            // 10. Ruta Hidroeléctrica del Caroní
            citySpec("Represa del Guri", "Guri", ColorGroup.AMBER, 265, 125),
            citySpec("Parque Cachamay", "Cachamay", ColorGroup.AMBER, 270, 125),
            citySpec("Parque La Llovizna", "La Llovizna", ColorGroup.AMBER, 280, 125),
            // 11. Gran Sabana & Tepuyes
            citySpec("Salto Ángel", "Salto Ángel", ColorGroup.CORAL, 290, 150),
            citySpec("Monte Roraima", "Roraima", ColorGroup.CORAL, 300, 150),
            citySpec("Canaima", "Canaima", ColorGroup.CORAL, 310, 150),
            // 12. Ciudad Bolívar Histórica
            citySpec("Puente Angostura", "Angostura", ColorGroup.INDIGO, 320, 150),
            citySpec("Casco Histórico Bolívar", "Casco Bol.", ColorGroup.INDIGO, 325, 150),
            citySpec("Mirador del Orinoco", "Mirador Or.", ColorGroup.INDIGO, 335, 150),
            // 13. Amazonas & Autana
            citySpec("Cerro Autana", "Autana", ColorGroup.LIME, 345, 150),
            citySpec("Puerto Ayacucho", "P. Ayacucho", ColorGroup.LIME, 350, 150),
            citySpec("Piedra del Cocuy", "Cocuy", ColorGroup.LIME, 360, 150),
            // 14. Llanos del Apure
            citySpec("Cinaruco-Capanaparo", "Capanaparo", ColorGroup.CRIMSON, 370, 175),
            citySpec("Estero de Camaguán", "Camaguán", ColorGroup.CRIMSON, 375, 175),
            citySpec("Puente María Nieves", "M. Nieves", ColorGroup.CRIMSON, 385, 175),
            // 15. Guárico Productivo
            citySpec("Embalse de Calabozo", "Emb. Calab.", ColorGroup.TURQUOISE, 395, 175),
            citySpec("Parque Aguaro-Guariquito", "Aguaro", ColorGroup.TURQUOISE, 400, 175),
            citySpec("Monumento San Juan", "Morros S.J.", ColorGroup.TURQUOISE, 410, 175),
            // 16. Barlovento & Higuerote
            citySpec("Cabo Codera", "Cabo Codera", ColorGroup.PLUM, 420, 175),
            citySpec("Chirimena", "Chirimena", ColorGroup.PLUM, 425, 175),
            citySpec("Laguna de Tacarigua", "Tacarigua", ColorGroup.PLUM, 435, 175),
            // 17. Litoral Central
            citySpec("Puerto de La Guaira", "Pto. Guaira", ColorGroup.OCHRE, 445, 200),
            citySpec("Macuto", "Macuto", ColorGroup.OCHRE, 450, 200),
            citySpec("Naiguatá", "Naiguatá", ColorGroup.OCHRE, 460, 200),
            // 18. Los Roques & Dependencias
            citySpec("Cayo de Agua", "Cayo Agua", ColorGroup.EMERALD, 470, 200),
            citySpec("Gran Roque", "Gran Roque", ColorGroup.EMERALD, 480, 200),
            citySpec("Archipiélago Las Aves", "Las Aves", ColorGroup.EMERALD, 490, 200),
            // 19. Aragua Turística
            citySpec("Colonia Tovar", "Col. Tovar", ColorGroup.MAGENTA, 500, 200),
            citySpec("Parque Henri Pittier", "H. Pittier", ColorGroup.MAGENTA, 510, 200),
            citySpec("Bahía de Cata", "Cata", ColorGroup.MAGENTA, 520, 200),
            // 20. Valles de Aragua
            citySpec("Monumento Samán de Güere", "Samán Güere", ColorGroup.NAVY, 530, 200),
            citySpec("Teatro Ópera Maracay", "Ópera Mcay", ColorGroup.NAVY, 540, 200),
            citySpec("San Mateo Histórica", "San Mateo", ColorGroup.NAVY, 550, 200),
            // 21. Carabobo Monumental
            citySpec("Campo de Carabobo", "Carabobo", ColorGroup.MINT, 560, 225),
            citySpec("Acuario de Valencia", "Acuario", ColorGroup.MINT, 570, 225),
            citySpec("Fortín Solano", "F. Solano", ColorGroup.MINT, 580, 225),
            // 22. Costa de Morrocoy
            citySpec("Cayo Sombrero", "C. Sombrero", ColorGroup.COPPER, 590, 225),
            citySpec("Chichiriviche", "Chichiri.", ColorGroup.COPPER, 600, 225),
            citySpec("Tucacas", "Tucacas", ColorGroup.COPPER, 610, 225),
            // 23. Yaracuy Místico
            citySpec("Montaña de Sorte", "Sorte", ColorGroup.COBALT, 620, 225),
            citySpec("Parque Yurubí", "Yurubí", ColorGroup.COBALT, 630, 225),
            citySpec("Guama Colonial", "Guama", ColorGroup.COBALT, 640, 225),
            // 24. Lara Musical & Artesanal
            citySpec("Obelisco Barquisimeto", "Obelisco", ColorGroup.RUBY, 650, 250),
            citySpec("Flor de Venezuela", "Flor Vzla", ColorGroup.RUBY, 660, 250),
            citySpec("Tintorero Artesanal", "Tintorero", ColorGroup.RUBY, 670, 250),
            // 25. Falcón & Médanos
            citySpec("Médanos de Coro", "Médanos", ColorGroup.GOLD, 680, 250),
            citySpec("Cabo San Román", "San Román", ColorGroup.GOLD, 690, 250),
            citySpec("Refinería Paraguaná", "Paraguaná", ColorGroup.GOLD, 700, 250),
            // 26. Lago de Maracaibo
            citySpec("Puente Rafael Urdaneta", "Pte. Lago", ColorGroup.OLIVE, 710, 250),
            citySpec("Relámpago del Catatumbo", "Catatumbo", ColorGroup.OLIVE, 720, 250),
            citySpec("Costa Oriental del Lago", "C.O.L.", ColorGroup.OLIVE, 730, 250),
            // 27. Zulia Cultural
            citySpec("Basílica de la Chinita", "Chinita", ColorGroup.SLATE, 740, 250),
            citySpec("Vereda del Lago", "Vereda Lago", ColorGroup.SLATE, 750, 250),
            citySpec("Castillo San Carlos", "San Carlos", ColorGroup.SLATE, 760, 250),
            // 28. Portuguesa & Barinas
            citySpec("Basílica de Coromoto", "Coromoto", ColorGroup.VIOLET, 770, 275),
            citySpec("Ríos de Acequias", "Acequias", ColorGroup.VIOLET, 780, 275),
            citySpec("Altamira de Cáceres", "Altamira", ColorGroup.VIOLET, 790, 275),
            // 29. Trujillo Colonial
            citySpec("Monumento a la Paz", "Mon. Paz", ColorGroup.ROSE, 800, 275),
            citySpec("La Puerta de Trujillo", "La Puerta", ColorGroup.ROSE, 810, 275),
            citySpec("Niquitao Histórico", "Niquitao", ColorGroup.ROSE, 820, 275),
            // 30. Sierra Nevada de Mérida
            citySpec("Teleférico Mukumbarí", "Mukumbarí", ColorGroup.CYAN, 835, 300),
            citySpec("Pico Bolívar", "Pico Bolívar", ColorGroup.CYAN, 845, 300),
            citySpec("Laguna de Mucubají", "Mucubají", ColorGroup.CYAN, 860, 300),
            // 31. Pueblos del Páramo
            citySpec("Jají Colonial", "Jají", ColorGroup.TERRACOTTA, 875, 300),
            citySpec("Valle La Culata", "La Culata", ColorGroup.TERRACOTTA, 885, 300),
            citySpec("Apartaderos", "Apartaderos", ColorGroup.TERRACOTTA, 900, 300),
            // 32. Táchira Andino
            citySpec("Peribeca", "Peribeca", ColorGroup.FOREST, 915, 300),
            citySpec("San Pedro del Río", "S. Pedro Río", ColorGroup.FOREST, 925, 300),
            citySpec("Páramo El Zumbador", "El Zumbador", ColorGroup.FOREST, 940, 300),
            // 33. Eje Miranda & Altos
            citySpec("El Hatillo", "El Hatillo", ColorGroup.BRONZE, 955, 325),
            citySpec("Parque El Ávila", "El Ávila", ColorGroup.BRONZE, 970, 325),
            citySpec("Sartenejas", "Sartenejas", ColorGroup.BRONZE, 985, 325),
            // 34. Caracas Este
            citySpec("Altamira Caracas", "Altamira Ccs", ColorGroup.SKY, 1000, 350),
            citySpec("Las Mercedes", "Las Mercedes", ColorGroup.SKY, 1020, 350),
            citySpec("Sabana Grande", "Sab. Grande", ColorGroup.SKY, 1040, 350),
            // 35. Caracas Cultural
            citySpec("Ciudad Universitaria", "UCV", ColorGroup.LAVENDER, 1060, 375),
            citySpec("Teresa Carreño", "T. Carreño", ColorGroup.LAVENDER, 1080, 375),
            citySpec("Paseo Los Próceres", "Los Próceres", ColorGroup.LAVENDER, 1100, 375),
            // 36. Élite Financiera
            citySpec("El Rosal Financiero", "El Rosal", ColorGroup.SAND, 1140, 400),
            citySpec("Valle Arriba Country", "Valle Arriba", ColorGroup.SAND, 1180, 400),
            citySpec("Centro Banaven Caracas", "Banaven", ColorGroup.SAND, 1250, 400)
        )

        return assembleBoard(totalTiles = 150, specials = specials, properties = megaProperties)
    }

    /**
     * Tablero Caribe (60 casillas): Islas, playas y puertos turísticos venezolanos.
     */
    fun createCaribe60Board(): List<BoardTile> {
        val specials = mapOf(
            0 to BoardTile(0, "Salida", "SALIDA", TileType.GO),
            2 to BoardTile(2, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            5 to BoardTile(5, "Alcabala Costera", "Alc. 150", TileType.TAX, taxAmount = 150),
            7 to BoardTile(7, "Ferry Conferry", "Conferry", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            11 to BoardTile(11, "Suerte", "Suerte", TileType.CHANCE),
            13 to BoardTile(13, "Corpoelec", "Corpoelec", TileType.UTILITY, ColorGroup.UTILITY, 150),

            15 to BoardTile(15, "El Helicoide / De Visita", "HELICOIDE", TileType.JAIL),
            18 to BoardTile(18, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            22 to BoardTile(22, "Puerto La Guaira", "Pto. Guaira", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            25 to BoardTile(25, "Suerte", "Suerte", TileType.CHANCE),
            28 to BoardTile(28, "Alcabala Marítima", "Alc. 180", TileType.TAX, taxAmount = 180),

            30 to BoardTile(30, "Parking Gratuito", "PARKING", TileType.FREE_PARKING),
            34 to BoardTile(34, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            37 to BoardTile(37, "Muelle Puerto Cabello", "Pto. Cabello", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            40 to BoardTile(40, "Hidrocentro", "Hidrocentro", TileType.UTILITY, ColorGroup.UTILITY, 150),
            43 to BoardTile(43, "Suerte", "Suerte", TileType.CHANCE),

            45 to BoardTile(45, "GNB", "GNB", TileType.GO_TO_JAIL),
            49 to BoardTile(49, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            52 to BoardTile(52, "Terminal Maracaibo", "T. Mcbo", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            55 to BoardTile(55, "Suerte", "Suerte", TileType.CHANCE),
            57 to BoardTile(57, "Alcabala de Aduana", "Alc. 220", TileType.TAX, taxAmount = 220)
        )

        // 39 propiedades costeras e insulares (13 grupos de 3)
        val caribeProperties = listOf(
            citySpec("Chirimena", "Chirimena", ColorGroup.BROWN, 70, 50),
            citySpec("Higuerote", "Higuerote", ColorGroup.BROWN, 75, 50),
            citySpec("Laguna de Tacarigua", "Tacarigua", ColorGroup.BROWN, 80, 50),

            citySpec("Playa Medina", "P. Medina", ColorGroup.LIGHT_BLUE, 100, 50),
            citySpec("Río Caribe", "Río Caribe", ColorGroup.LIGHT_BLUE, 110, 50),
            citySpec("Playa Colorada", "P. Colorada", ColorGroup.LIGHT_BLUE, 120, 50),

            citySpec("Bahía de Mochima", "Mochima", ColorGroup.PINK, 140, 75),
            citySpec("Isla de Plata", "I. Plata", ColorGroup.PINK, 150, 75),
            citySpec("Playa El Morro", "El Morro", ColorGroup.PINK, 160, 75),

            citySpec("Choroní", "Choroní", ColorGroup.ORANGE, 180, 100),
            citySpec("Bahía de Cata", "Cata", ColorGroup.ORANGE, 190, 100),
            citySpec("Cuyagua", "Cuyagua", ColorGroup.ORANGE, 200, 100),

            citySpec("Patánemo", "Patanemo", ColorGroup.RED, 220, 100),
            citySpec("Isla Larga", "Isla Larga", ColorGroup.RED, 230, 100),
            citySpec("Tucacas", "Tucacas", ColorGroup.RED, 240, 100),

            citySpec("Chichiriviche", "Chichiriv.", ColorGroup.YELLOW, 260, 125),
            citySpec("Cayo Sombrero", "C. Sombrero", ColorGroup.YELLOW, 270, 125),
            citySpec("Cayo Pescadores", "Pescadores", ColorGroup.YELLOW, 280, 125),

            citySpec("Adícora", "Adícora", ColorGroup.GREEN, 300, 150),
            citySpec("Cabo San Román", "San Román", ColorGroup.GREEN, 310, 150),
            citySpec("Isla Zapara", "Zapara", ColorGroup.GREEN, 320, 150),

            citySpec("Macuto", "Macuto", ColorGroup.DARK_BLUE, 340, 150),
            citySpec("Caraballeda", "Caraballeda", ColorGroup.DARK_BLUE, 350, 150),
            citySpec("Los Caracas", "Los Caracas", ColorGroup.DARK_BLUE, 360, 150),

            citySpec("Isla de Cubagua", "Cubagua", ColorGroup.TEAL, 380, 175),
            citySpec("Isla de Coche", "Coche", ColorGroup.TEAL, 390, 175),
            citySpec("Los Frailes", "Los Frailes", ColorGroup.TEAL, 400, 175),

            citySpec("Playa El Agua", "P. El Agua", ColorGroup.AMBER, 420, 200),
            citySpec("Playa Parguito", "Parguito", ColorGroup.AMBER, 430, 200),
            citySpec("Pampatar", "Pampatar", ColorGroup.AMBER, 445, 200),

            citySpec("Isla La Tortuga", "La Tortuga", ColorGroup.CORAL, 465, 200),
            citySpec("La Blanquilla", "Blanquilla", ColorGroup.CORAL, 480, 200),
            citySpec("Los Testigos", "Testigos", ColorGroup.CORAL, 495, 200),

            citySpec("Anaco", "Anaco", ColorGroup.INDIGO, 510, 225),
            citySpec("Lechería Costera", "Lechería", ColorGroup.INDIGO, 525, 225),
            citySpec("Porlamar Caribe", "Porlamar", ColorGroup.INDIGO, 540, 225),

            citySpec("Cayo de Agua", "Cayo Agua", ColorGroup.EMERALD, 570, 250),
            citySpec("Francisquí", "Francisquí", ColorGroup.EMERALD, 595, 250),
            citySpec("Gran Roque", "Gran Roque", ColorGroup.EMERALD, 620, 250)
        )

        return assembleBoard(totalTiles = 60, specials = specials, properties = caribeProperties)
    }

    /**
     * Tablero Andes y Llanos (100 casillas): Cordillera andina, páramos y sabanas.
     */
    fun createAndesLlanos100Board(): List<BoardTile> {
        val specials = mapOf(
            0 to BoardTile(0, "Salida", "SALIDA", TileType.GO),
            3 to BoardTile(3, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            6 to BoardTile(6, "Alcabala de Piedemonte", "Alc. 150", TileType.TAX, taxAmount = 150),
            10 to BoardTile(10, "Teleférico Mukumbarí", "Mukumbarí", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            14 to BoardTile(14, "Suerte", "Suerte", TileType.CHANCE),
            18 to BoardTile(18, "Corpoelec", "Corpoelec", TileType.UTILITY, ColorGroup.UTILITY, 150),
            22 to BoardTile(22, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),

            25 to BoardTile(25, "El Helicoide / De Visita", "HELICOIDE", TileType.JAIL),
            29 to BoardTile(29, "Suerte", "Suerte", TileType.CHANCE),
            33 to BoardTile(33, "Alcabala del Páramo", "Alc. 180", TileType.TAX, taxAmount = 180),
            37 to BoardTile(37, "Expreso Los Llanos", "Exp. Llanos", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            41 to BoardTile(41, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            44 to BoardTile(44, "Suerte", "Suerte", TileType.CHANCE),
            48 to BoardTile(48, "Hidroandes", "Hidroandes", TileType.UTILITY, ColorGroup.UTILITY, 150),

            50 to BoardTile(50, "Parking Gratuito", "PARKING", TileType.FREE_PARKING),
            54 to BoardTile(54, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            58 to BoardTile(58, "Alcabala Llanera", "Alc. 170", TileType.TAX, taxAmount = 170),
            62 to BoardTile(62, "Tren de los Andes", "Tren Andes", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            66 to BoardTile(66, "Suerte", "Suerte", TileType.CHANCE),
            70 to BoardTile(70, "Pdvsa Gas", "Pdvsa Gas", TileType.UTILITY, ColorGroup.UTILITY, 150),
            73 to BoardTile(73, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),

            75 to BoardTile(75, "GNB", "GNB", TileType.GO_TO_JAIL),
            79 to BoardTile(79, "Suerte", "Suerte", TileType.CHANCE),
            83 to BoardTile(83, "Alcabala de Frontera", "Alc. 200", TileType.TAX, taxAmount = 200),
            87 to BoardTile(87, "Terminal Barinas", "T. Barinas", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            91 to BoardTile(91, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            95 to BoardTile(95, "Suerte", "Suerte", TileType.CHANCE),
            98 to BoardTile(98, "Alcabala de la Cordillera", "Alc. 240", TileType.TAX, taxAmount = 240)
        )

        // 72 propiedades andinas y llaneras (24 grupos de 3)
        val andesProperties = listOf(
            citySpec("El Baúl", "El Baúl", ColorGroup.BROWN, 65, 50),
            citySpec("Tinaquillo", "Tinaquillo", ColorGroup.BROWN, 70, 50),
            citySpec("San Carlos", "San Carlos", ColorGroup.BROWN, 75, 50),

            citySpec("Elorza", "Elorza", ColorGroup.LIGHT_BLUE, 85, 50),
            citySpec("Mantecal", "Mantecal", ColorGroup.LIGHT_BLUE, 90, 50),
            citySpec("Bruzual", "Bruzual", ColorGroup.LIGHT_BLUE, 95, 50),

            citySpec("Achaguas", "Achaguas", ColorGroup.PINK, 105, 75),
            citySpec("Biruaca", "Biruaca", ColorGroup.PINK, 110, 75),
            citySpec("San Fernando de Apure", "San Fernando", ColorGroup.PINK, 120, 75),

            citySpec("Guasdualito", "Guasdualito", ColorGroup.ORANGE, 130, 75),
            citySpec("La Victoria Apure", "Victoria Ap.", ColorGroup.ORANGE, 135, 75),
            citySpec("El Nula", "El Nula", ColorGroup.ORANGE, 145, 75),

            citySpec("Camaguán", "Camaguán", ColorGroup.RED, 155, 100),
            citySpec("Calabozo", "Calabozo", ColorGroup.RED, 165, 100),
            citySpec("Guayabal", "Guayabal", ColorGroup.RED, 170, 100),

            citySpec("Ortiz", "Ortiz", ColorGroup.YELLOW, 180, 100),
            citySpec("El Sombrero", "El Sombrero", ColorGroup.YELLOW, 190, 100),
            citySpec("Valle de la Pascua", "V. Pascua", ColorGroup.YELLOW, 200, 100),

            citySpec("Tucupido", "Tucupido", ColorGroup.GREEN, 210, 125),
            citySpec("Zaraza", "Zaraza", ColorGroup.GREEN, 220, 125),
            citySpec("Anaco", "Anaco", ColorGroup.GREEN, 230, 125),

            citySpec("Turén", "Turén", ColorGroup.DARK_BLUE, 240, 125),
            citySpec("Araure", "Araure", ColorGroup.DARK_BLUE, 250, 125),
            citySpec("Acarigua", "Acarigua", ColorGroup.DARK_BLUE, 260, 125),

            citySpec("Ospino", "Ospino", ColorGroup.TEAL, 270, 150),
            citySpec("Biscucuy", "Biscucuy", ColorGroup.TEAL, 280, 150),
            citySpec("Guanare", "Guanare", ColorGroup.TEAL, 290, 150),

            citySpec("Sabaneta", "Sabaneta", ColorGroup.AMBER, 300, 150),
            citySpec("Barinitas", "Barinitas", ColorGroup.AMBER, 310, 150),
            citySpec("Barinas", "Barinas", ColorGroup.AMBER, 320, 150),

            citySpec("Socopó", "Socopó", ColorGroup.CORAL, 330, 150),
            citySpec("Santa Bárbara Barinas", "Sta. Bárbara", ColorGroup.CORAL, 340, 150),
            citySpec("Altamira de Cáceres", "Altamira Bar.", ColorGroup.CORAL, 350, 150),

            citySpec("Boconó", "Boconó", ColorGroup.INDIGO, 360, 175),
            citySpec("Niquitao", "Niquitao", ColorGroup.INDIGO, 370, 175),
            citySpec("Trujillo", "Trujillo", ColorGroup.INDIGO, 380, 175),

            citySpec("Carache", "Carache", ColorGroup.LIME, 390, 175),
            citySpec("Escuque", "Escuque", ColorGroup.LIME, 400, 175),
            citySpec("Valera", "Valera", ColorGroup.LIME, 415, 175),

            citySpec("La Puerta", "La Puerta", ColorGroup.CRIMSON, 425, 200),
            citySpec("Timotes", "Timotes", ColorGroup.CRIMSON, 435, 200),
            citySpec("Chachopo", "Chachopo", ColorGroup.CRIMSON, 445, 200),

            citySpec("Apartaderos", "Apartaderos", ColorGroup.TURQUOISE, 460, 200),
            citySpec("San Rafael Mucuchíes", "San Rafael", ColorGroup.TURQUOISE, 470, 200),
            citySpec("Mucuchíes", "Mucuchíes", ColorGroup.TURQUOISE, 480, 200),

            citySpec("Santo Domingo", "Sto. Domingo", ColorGroup.PLUM, 495, 225),
            citySpec("Pueblo Llano", "Pueblo Llano", ColorGroup.PLUM, 505, 225),
            citySpec("Tabay", "Tabay", ColorGroup.PLUM, 515, 225),

            citySpec("Valle La Culata", "La Culata", ColorGroup.OCHRE, 530, 225),
            citySpec("Jají", "Jají", ColorGroup.OCHRE, 540, 225),
            citySpec("Mérida", "Mérida", ColorGroup.OCHRE, 555, 225),

            citySpec("Lagunillas Mérida", "Lagunillas", ColorGroup.EMERALD, 570, 250),
            citySpec("Tovar", "Tovar", ColorGroup.EMERALD, 580, 250),
            citySpec("Bailadores", "Bailadores", ColorGroup.EMERALD, 595, 250),

            citySpec("El Vigía", "El Vigía", ColorGroup.MAGENTA, 610, 250),
            citySpec("Santa Cruz de Mora", "Sta. Cruz", ColorGroup.MAGENTA, 620, 250),
            citySpec("Ejido", "Ejido", ColorGroup.MAGENTA, 635, 250),

            citySpec("La Grita", "La Grita", ColorGroup.NAVY, 650, 275),
            citySpec("Seboruco", "Seboruco", ColorGroup.NAVY, 665, 275),
            citySpec("Páramo El Zumbador", "El Zumbador", ColorGroup.NAVY, 680, 275),

            citySpec("San Pedro del Río", "S. Pedro Río", ColorGroup.MINT, 695, 275),
            citySpec("Michelena", "Michelena", ColorGroup.MINT, 710, 275),
            citySpec("Lobatera", "Lobatera", ColorGroup.MINT, 725, 275),

            citySpec("Peribeca", "Peribeca", ColorGroup.COPPER, 740, 300),
            citySpec("Capacho", "Capacho", ColorGroup.COPPER, 755, 300),
            citySpec("Rubio", "Rubio", ColorGroup.COPPER, 770, 300),

            citySpec("Ureña", "Ureña", ColorGroup.COBALT, 790, 325),
            citySpec("San Antonio Táchira", "S. Antonio", ColorGroup.COBALT, 810, 325),
            citySpec("Táriba", "Táriba", ColorGroup.COBALT, 830, 325),

            citySpec("Laguna de Mucubají", "Mucubají", ColorGroup.GOLD, 860, 350),
            citySpec("Pico El Águila", "Pico Águila", ColorGroup.GOLD, 890, 350),
            citySpec("San Cristóbal", "S. Cristóbal", ColorGroup.GOLD, 920, 350)
        )

        return assembleBoard(totalTiles = 100, specials = specials, properties = andesProperties)
    }

    /**
     * Tablero Circuito Petrolero (120 casillas): Faja del Orinoco, refinerías, campos y puertos.
     */
    fun createPetrolero120Board(): List<BoardTile> {
        val specials = mapOf(
            0 to BoardTile(0, "Salida", "SALIDA", TileType.GO),
            3 to BoardTile(3, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            7 to BoardTile(7, "Alcabala de Campos", "Alc. 160", TileType.TAX, taxAmount = 160),
            11 to BoardTile(11, "Oleoducto de Oriente", "Oleoducto", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            15 to BoardTile(15, "Suerte", "Suerte", TileType.CHANCE),
            19 to BoardTile(19, "Corpoelec", "Corpoelec", TileType.UTILITY, ColorGroup.UTILITY, 150),
            23 to BoardTile(23, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            27 to BoardTile(27, "Suerte", "Suerte", TileType.CHANCE),

            30 to BoardTile(30, "El Helicoide / De Visita", "HELICOIDE", TileType.JAIL),
            34 to BoardTile(34, "Alcabala de Refinería", "Alc. 180", TileType.TAX, taxAmount = 180),
            38 to BoardTile(38, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            42 to BoardTile(42, "Terminal Petrolero José", "Term. José", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            46 to BoardTile(46, "Suerte", "Suerte", TileType.CHANCE),
            50 to BoardTile(50, "Hidrocentro", "Hidrocentro", TileType.UTILITY, ColorGroup.UTILITY, 150),
            54 to BoardTile(54, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            57 to BoardTile(57, "Alcabala de Paraguaná", "Alc. 200", TileType.TAX, taxAmount = 200),

            60 to BoardTile(60, "Parking Gratuito", "PARKING", TileType.FREE_PARKING),
            64 to BoardTile(64, "Suerte", "Suerte", TileType.CHANCE),
            68 to BoardTile(68, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            72 to BoardTile(72, "Terminal Lacustre", "Term. Lago", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            76 to BoardTile(76, "Suerte", "Suerte", TileType.CHANCE),
            80 to BoardTile(80, "Pdvsa Gas", "Pdvsa Gas", TileType.UTILITY, ColorGroup.UTILITY, 150),
            84 to BoardTile(84, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            87 to BoardTile(87, "Alcabala Lacustre", "Alc. 190", TileType.TAX, taxAmount = 190),

            90 to BoardTile(90, "GNB", "GNB", TileType.GO_TO_JAIL),
            94 to BoardTile(94, "Suerte", "Suerte", TileType.CHANCE),
            98 to BoardTile(98, "Alcabala del Orinoco", "Alc. 220", TileType.TAX, taxAmount = 220),
            102 to BoardTile(102, "Ferrocarril Orinoco", "Ferr. Orin.", TileType.RAILROAD, ColorGroup.RAILROAD, 200, rents = listOf(25, 50, 100, 200)),
            106 to BoardTile(106, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            110 to BoardTile(110, "Planta Termoeléctrica", "Termoeléct.", TileType.UTILITY, ColorGroup.UTILITY, 150),
            113 to BoardTile(113, "Suerte", "Suerte", TileType.CHANCE),
            116 to BoardTile(116, "Caja de Comunidad", "Caja", TileType.COMMUNITY_CHEST),
            118 to BoardTile(118, "Alcabala Energética", "Alc. 260", TileType.TAX, taxAmount = 260)
        )

        // 87 propiedades petroleras, gasíferas e industriales (29 grupos de 3)
        val petroleroProperties = listOf(
            citySpec("Pedernales", "Pedernales", ColorGroup.BROWN, 65, 50),
            citySpec("Tucupita Delta", "Tucupita", ColorGroup.BROWN, 70, 50),
            citySpec("Temblador", "Temblador", ColorGroup.BROWN, 75, 50),

            citySpec("Quiriquire", "Quiriquire", ColorGroup.LIGHT_BLUE, 85, 50),
            citySpec("Caripito", "Caripito", ColorGroup.LIGHT_BLUE, 90, 50),
            citySpec("Jusepín", "Jusepín", ColorGroup.LIGHT_BLUE, 95, 50),

            citySpec("Punta de Mata", "Pta. Mata", ColorGroup.PINK, 105, 75),
            citySpec("El Furrial", "El Furrial", ColorGroup.PINK, 115, 75),
            citySpec("Aguasay", "Aguasay", ColorGroup.PINK, 120, 75),

            citySpec("Anaco", "Anaco", ColorGroup.ORANGE, 130, 75),
            citySpec("Campo Santa Rosa", "Sta. Rosa", ColorGroup.ORANGE, 140, 75),
            citySpec("San Joaquín Gas", "S. Joaquín", ColorGroup.ORANGE, 145, 75),

            citySpec("Cantaura", "Cantaura", ColorGroup.RED, 155, 100),
            citySpec("San Tomé", "San Tomé", ColorGroup.RED, 165, 100),
            citySpec("El Tigre", "El Tigre", ColorGroup.RED, 175, 100),

            citySpec("Pariaguán", "Pariaguán", ColorGroup.YELLOW, 185, 100),
            citySpec("Zuata", "Zuata", ColorGroup.YELLOW, 195, 100),
            citySpec("Campo Hamaca", "Hamaca", ColorGroup.YELLOW, 205, 100),

            citySpec("Cerro Negro", "Cerro Negro", ColorGroup.GREEN, 215, 125),
            citySpec("Petrocedeño", "Petrocedeño", ColorGroup.GREEN, 225, 125),
            citySpec("Campo Carabobo Faja", "Carabobo Fj.", ColorGroup.GREEN, 235, 125),

            citySpec("Complejo José", "C. José", ColorGroup.DARK_BLUE, 245, 125),
            citySpec("Refinería Puerto La Cruz", "Ref. PLC", ColorGroup.DARK_BLUE, 255, 125),
            citySpec("Guanta Portuaria", "Guanta", ColorGroup.DARK_BLUE, 265, 125),

            citySpec("Valle de la Pascua Gas", "V. Pascua", ColorGroup.TEAL, 275, 150),
            citySpec("Las Mercedes del Llano", "L. Mercedes", ColorGroup.TEAL, 285, 150),
            citySpec("Barinas Silvestre", "Silvestre", ColorGroup.TEAL, 295, 150),

            citySpec("Mene Grande", "Mene Grande", ColorGroup.AMBER, 305, 150),
            citySpec("Bachaquero", "Bachaquero", ColorGroup.AMBER, 315, 150),
            citySpec("Lagunillas Costa", "Lagunillas", ColorGroup.AMBER, 325, 150),

            citySpec("Tía Juana", "Tía Juana", ColorGroup.CORAL, 340, 150),
            citySpec("Ciudad Ojeda", "Cd. Ojeda", ColorGroup.CORAL, 350, 150),
            citySpec("Cabimas", "Cabimas", ColorGroup.CORAL, 360, 150),

            citySpec("Santa Rita Zulia", "Sta. Rita", ColorGroup.INDIGO, 375, 175),
            citySpec("Los Puertos Altagracia", "Altagracia", ColorGroup.INDIGO, 385, 175),
            citySpec("El Tablazo Petroquímica", "El Tablazo", ColorGroup.INDIGO, 400, 175),

            citySpec("La Concepción", "Concepción", ColorGroup.LIME, 415, 175),
            citySpec("Campo Boscán", "Boscán", ColorGroup.LIME, 425, 175),
            citySpec("Machiques", "Machiques", ColorGroup.LIME, 435, 175),

            citySpec("Casigua El Cubo", "El Cubo", ColorGroup.CRIMSON, 450, 200),
            citySpec("La Fría Industrial", "La Fría", ColorGroup.CRIMSON, 460, 200),
            citySpec("Encontrados", "Encontrados", ColorGroup.CRIMSON, 470, 200),

            citySpec("Cardón", "Cardón", ColorGroup.TURQUOISE, 485, 200),
            citySpec("Amuay", "Amuay", ColorGroup.TURQUOISE, 500, 200),
            citySpec("Punto Fijo CRP", "Punto Fijo", ColorGroup.TURQUOISE, 515, 200),

            citySpec("Bajo Grande", "Bajo Grande", ColorGroup.PLUM, 530, 225),
            citySpec("Punta Cardón", "Pta. Cardón", ColorGroup.PLUM, 540, 225),
            citySpec("Coro Gasoducto", "Coro Gas", ColorGroup.PLUM, 555, 225),

            citySpec("Morón Petroquímica", "Morón", ColorGroup.OCHRE, 570, 225),
            citySpec("Refinería El Palito", "El Palito", ColorGroup.OCHRE, 585, 225),
            citySpec("Puerto Cabello Dique", "Pto. Cabello", ColorGroup.OCHRE, 600, 225),

            citySpec("Planta Centro", "Planta Ctro.", ColorGroup.EMERALD, 615, 250),
            citySpec("Zona Industrial Valencia", "Z.I. Valencia", ColorGroup.EMERALD, 630, 250),
            citySpec("Zona Industrial Maracay", "Z.I. Maracay", ColorGroup.EMERALD, 645, 250),

            citySpec("Matanzas Guayana", "Matanzas", ColorGroup.MAGENTA, 660, 250),
            citySpec("Complejo Sidor", "Sidor", ColorGroup.MAGENTA, 675, 250),
            citySpec("Venalum Puerto Ordaz", "Venalum", ColorGroup.MAGENTA, 690, 250),

            citySpec("Alcasa Caroní", "Alcasa", ColorGroup.NAVY, 705, 275),
            citySpec("Bauxilum Los Pijiguaos", "Pijiguaos", ColorGroup.NAVY, 720, 275),
            citySpec("Ferrominera Bolívar", "Ferrominera", ColorGroup.NAVY, 735, 275),

            citySpec("Represa Macagua", "Macagua", ColorGroup.MINT, 750, 275),
            citySpec("Represa Caruachi", "Caruachi", ColorGroup.MINT, 765, 275),
            citySpec("Represa Tocoma", "Tocoma", ColorGroup.MINT, 780, 275),

            citySpec("Central Guri", "Guri", ColorGroup.COPPER, 800, 300),
            citySpec("Upata Minera", "Upata", ColorGroup.COPPER, 815, 300),
            citySpec("Guasipati", "Guasipati", ColorGroup.COPPER, 830, 300),

            citySpec("El Callao Oro", "El Callao", ColorGroup.COBALT, 850, 300),
            citySpec("Tumeremo", "Tumeremo", ColorGroup.COBALT, 865, 300),
            citySpec("Las Claritas", "Las Claritas", ColorGroup.COBALT, 880, 300),

            citySpec("Güiria Gas Mariscal", "Güiria Gas", ColorGroup.RUBY, 900, 325),
            citySpec("Plataforma Deltana", "Deltana", ColorGroup.RUBY, 915, 325),
            citySpec("Proyecto Dragón", "P. Dragón", ColorGroup.RUBY, 930, 325),

            citySpec("Campo Morichal", "Morichal", ColorGroup.GOLD, 950, 325),
            citySpec("Campo Junín", "Junín", ColorGroup.GOLD, 965, 325),
            citySpec("Campo Boyacá", "Boyacá", ColorGroup.GOLD, 985, 325),

            citySpec("Campo Ayacucho", "Ayacucho", ColorGroup.OLIVE, 1005, 350),
            citySpec("Puerto Ordaz Alta Vista", "Alta Vista", ColorGroup.OLIVE, 1025, 350),
            citySpec("Ciudad Guayana", "Cd. Guayana", ColorGroup.OLIVE, 1045, 350),

            citySpec("Torre La Campiña", "La Campiña", ColorGroup.SLATE, 1070, 375),
            citySpec("Chuao Corporativo", "Chuao", ColorGroup.SLATE, 1095, 375),
            citySpec("Los Palos Grandes", "Palos Grandes", ColorGroup.SLATE, 1120, 375),

            citySpec("Plaza Venezuela", "Pza. Vzla", ColorGroup.VIOLET, 1150, 375),
            citySpec("Bello Monte", "Bello Monte", ColorGroup.VIOLET, 1175, 375),
            citySpec("Chacaíto Energético", "Chacaíto", ColorGroup.VIOLET, 1200, 375),

            citySpec("Centro Petrolero Maracaibo", "Ctro. Mcbo", ColorGroup.SAND, 1230, 400),
            citySpec("Las Mercedes Torre", "L. Mercedes T.", ColorGroup.SAND, 1260, 400),
            citySpec("Edificio Sede Caracas", "Sede Caracas", ColorGroup.SAND, 1300, 400)
        )

        return assembleBoard(totalTiles = 120, specials = specials, properties = petroleroProperties)
    }

    private fun assembleBoard(
        totalTiles: Int,
        specials: Map<Int, BoardTile>,
        properties: List<PropertySpec>
    ): List<BoardTile> {
        val result = ArrayList<BoardTile>(totalTiles)
        var propCursor = 0
        for (index in 0 until totalTiles) {
            val special = specials[index]
            if (special != null) {
                result.add(special)
            } else {
                val spec = properties.getOrNull(propCursor++)
                    ?: error("Falta definición de propiedad para casilla $index en tablero de $totalTiles")
                result.add(
                    BoardTile(
                        index = index,
                        name = spec.name,
                        shortName = spec.shortName,
                        type = TileType.PROPERTY,
                        group = spec.group,
                        price = spec.price,
                        houseCost = spec.houseCost,
                        rents = spec.rents
                    )
                )
            }
        }
        require(propCursor == properties.size) {
            "Propiedades no asignadas (${properties.size - propCursor}) en tablero de $totalTiles"
        }
        return result
    }

    val chanceCards: List<GameCard> = listOf(
        GameCard("ch1", CardDeckType.CHANCE, "Avanza hasta la Salida", "Ve directamente a la casilla de Salida y cobra 200 arepas.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("ch2", CardDeckType.CHANCE, "Viaje turístico", "Avanza por la ruta turística. Si pasas por Salida, cobra 200 arepas.", CardActionType.MOVE_TO, targetTile = 34),
        GameCard("ch3", CardDeckType.CHANCE, "Visita capitalina", "Avanza hasta la recta final del circuito.", CardActionType.MOVE_TO, targetTile = 39),
        GameCard("ch4", CardDeckType.CHANCE, "Ruta oriental", "Avanza a la siguiente zona comercial. Si pasas por Salida, cobra 200 arepas.", CardActionType.MOVE_TO, targetTile = 11),
        GameCard("ch5", CardDeckType.CHANCE, "Estación más cercana", "Avanza hasta la estación de tren más cercana.", CardActionType.NEAREST_RAILROAD),
        GameCard("ch6", CardDeckType.CHANCE, "Servicio más cercano", "Avanza hasta la compañía de servicios más cercana.", CardActionType.NEAREST_UTILITY),
        GameCard("ch7", CardDeckType.CHANCE, "Dividendos bancarios", "El banco te paga un dividendo de 50 arepas.", CardActionType.COLLECT_BANK, amount = 50),
        GameCard("ch8", CardDeckType.CHANCE, "Sal de El Helicoide Gratis", "Conserva esta carta en tu inventario hasta que la necesites.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("ch9", CardDeckType.CHANCE, "Retrocede 3 casillas", "Retrocede exactamente 3 casillas.", CardActionType.MOVE_BACK, amount = 3),
        GameCard("ch10", CardDeckType.CHANCE, "¡Ve a El Helicoide!", "Orden de la GNB: ve directamente a El Helicoide sin pasar por Salida.", CardActionType.GO_TO_JAIL),
        GameCard("ch11", CardDeckType.CHANCE, "Reparaciones generales", "Paga 25 arepas por cada casa y 100 arepas por cada hotel que poseas.", CardActionType.REPAIRS, perHouseCost = 25, perHotelCost = 100),
        GameCard("ch12", CardDeckType.CHANCE, "Multa en alcabala", "Paga una multa vial de 15 arepas.", CardActionType.PAY_BANK, amount = 15),
        GameCard("ch13", CardDeckType.CHANCE, "Excursión ferroviaria", "Avanza hasta el primer sistema de metro. Si pasas por Salida, cobra 200 arepas.", CardActionType.MOVE_TO, targetTile = 5),
        GameCard("ch14", CardDeckType.CHANCE, "Presidente de la junta", "Paga 50 arepas a cada jugador activo.", CardActionType.PAY_ALL_PLAYERS, amount = 50),
        GameCard("ch15", CardDeckType.CHANCE, "Tiquete Expreso (+3)", "Guarda esta carta en tu inventario para avanzar 3 casillas extra en tu turno.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.EXPRESS_BOOST),
        GameCard("ch16", CardDeckType.CHANCE, "Bono Petrolero (+150)", "Guarda este bono en tu inventario y canjéalo por 150 arepas cuando lo necesites.", CardActionType.COLLECT_INVENTORY_CARD, amount = 150, inventoryCardType = InventoryCardType.PETROL_BONUS)
    )

    val communityChestCards: List<GameCard> = listOf(
        GameCard("cc1", CardDeckType.COMMUNITY_CHEST, "Avanza hasta la Salida", "Ve directamente a Salida y cobra 200 arepas.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("cc2", CardDeckType.COMMUNITY_CHEST, "Error del banco a tu favor", "El banco cometió un error. Cobra 200 arepas.", CardActionType.COLLECT_BANK, amount = 200),
        GameCard("cc3", CardDeckType.COMMUNITY_CHEST, "Factura médica", "Paga 50 arepas por gastos médicos.", CardActionType.PAY_BANK, amount = 50),
        GameCard("cc4", CardDeckType.COMMUNITY_CHEST, "Venta de acciones", "Por la venta de tus acciones recibes 50 arepas.", CardActionType.COLLECT_BANK, amount = 50),
        GameCard("cc5", CardDeckType.COMMUNITY_CHEST, "Sal de El Helicoide Gratis", "Puedes guardar esta carta en tu inventario para salir gratis de El Helicoide.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("cc6", CardDeckType.COMMUNITY_CHEST, "¡Ve a El Helicoide!", "Te detuvo la GNB. Ve directamente a El Helicoide sin cobrar Salida.", CardActionType.GO_TO_JAIL),
        GameCard("cc7", CardDeckType.COMMUNITY_CHEST, "Noche de gala", "Cobra 50 arepas de cada jugador por entradas de teatro.", CardActionType.COLLECT_FROM_ALL, amount = 50),
        GameCard("cc8", CardDeckType.COMMUNITY_CHEST, "Fondo de vacaciones", "Vence tu fondo vacacional. Recibe 100 arepas.", CardActionType.COLLECT_BANK, amount = 100),
        GameCard("cc9", CardDeckType.COMMUNITY_CHEST, "Salvoconducto de Alcabala", "Guarda esta carta en tu inventario para exonerar tu próxima Alcabala.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.ALCABALA_EXEMPTION),
        GameCard("cc10", CardDeckType.COMMUNITY_CHEST, "¡Es tu cumpleaños!", "Cobra 10 arepas de cada jugador.", CardActionType.COLLECT_FROM_ALL, amount = 10),
        GameCard("cc11", CardDeckType.COMMUNITY_CHEST, "Seguro de vida", "Tu seguro de vida vence. Cobra 100 arepas.", CardActionType.COLLECT_BANK, amount = 100),
        GameCard("cc12", CardDeckType.COMMUNITY_CHEST, "Gastos hospitalarios", "Paga 100 arepas al hospital.", CardActionType.PAY_BANK, amount = 100),
        GameCard("cc13", CardDeckType.COMMUNITY_CHEST, "Matrícula escolar", "Paga 50 arepas de colegiatura.", CardActionType.PAY_BANK, amount = 50),
        GameCard("cc14", CardDeckType.COMMUNITY_CHEST, "Escudo de Inquilino (50%)", "Guarda este escudo en tu inventario para reducir a la mitad un alquiler.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.RENT_DISCOUNT_SHIELD),
        GameCard("cc15", CardDeckType.COMMUNITY_CHEST, "Evaluación callejera", "Paga 40 arepas por cada casa y 115 arepas por cada hotel.", CardActionType.REPAIRS, perHouseCost = 40, perHotelCost = 115),
        GameCard("cc16", CardDeckType.COMMUNITY_CHEST, "Segundo premio cultural", "Has ganado el segundo premio en un certamen. Cobra 10 arepas.", CardActionType.COLLECT_BANK, amount = 10)
    )

    private val caribe60ChanceCards: List<GameCard> = listOf(
        GameCard("car60_ch1", CardDeckType.CHANCE, "Zarpa desde Salida", "Regresa al muelle de Salida y cobra tu bono.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("car60_ch2", CardDeckType.CHANCE, "Travesía a Gran Roque", "Vuela directo a Gran Roque. Si pasas por Salida, cobras.", CardActionType.MOVE_TO, targetTile = 59),
        GameCard("car60_ch3", CardDeckType.CHANCE, "Escala gasífera en Anaco", "Desvíate por la ruta oriental hasta Anaco.", CardActionType.MOVE_TO, targetTile = 51),
        GameCard("car60_ch4", CardDeckType.CHANCE, "Escapada a Playa Colorada", "Avanza a las arenas doradas de Playa Colorada.", CardActionType.MOVE_TO, targetTile = 9),
        GameCard("car60_ch5", CardDeckType.CHANCE, "Ferry más cercano", "Navega hasta el muelle o ferry más cercano.", CardActionType.NEAREST_RAILROAD),
        GameCard("car60_ch6", CardDeckType.CHANCE, "Planta costera más cercana", "Avanza al servicio básico más cercano.", CardActionType.NEAREST_UTILITY),
        GameCard("car60_ch7", CardDeckType.CHANCE, "Regata turística", "Tu posada costera ganó la regata. Cobra 75 arepas.", CardActionType.COLLECT_BANK, amount = 75),
        GameCard("car60_ch8", CardDeckType.CHANCE, "Sal de El Helicoide Gratis", "Conserva esta carta náutica para salir libre de El Helicoide.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("car60_ch9", CardDeckType.CHANCE, "Marea contraria", "El oleaje te hace retroceder 3 casillas.", CardActionType.MOVE_BACK, amount = 3),
        GameCard("car60_ch10", CardDeckType.CHANCE, "Patrulla guardacostas", "La GNB interceptó tu peñero. Ve directo a El Helicoide.", CardActionType.GO_TO_JAIL),
        GameCard("car60_ch11", CardDeckType.CHANCE, "Mantenimiento de muelles", "El salitre exige pintar posadas: 25 por casa y 100 por hotel.", CardActionType.REPAIRS, perHouseCost = 25, perHotelCost = 100),
        GameCard("car60_ch12", CardDeckType.CHANCE, "Peaje marítimo", "Paga 25 arepas de derecho de atraque.", CardActionType.PAY_BANK, amount = 25),
        GameCard("car60_ch13", CardDeckType.CHANCE, "Boleta en Conferry", "Avanza al primer ferry en Conferry.", CardActionType.MOVE_TO, targetTile = 7),
        GameCard("car60_ch14", CardDeckType.CHANCE, "Brindis frente al mar", "Invita a toda la mesa en Margarita: paga 40 arepas a cada jugador.", CardActionType.PAY_ALL_PLAYERS, amount = 40),
        GameCard("car60_ch15", CardDeckType.CHANCE, "Viento a favor (+3)", "Guarda este Tiquete Expreso para avanzar 3 casillas extra.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.EXPRESS_BOOST),
        GameCard("car60_ch16", CardDeckType.CHANCE, "Bono Pesquero y Petrolero (+150)", "Guarda este bono de 150 arepas en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, amount = 150, inventoryCardType = InventoryCardType.PETROL_BONUS)
    )

    private val caribe60ChestCards: List<GameCard> = listOf(
        GameCard("car60_cc1", CardDeckType.COMMUNITY_CHEST, "Regreso a puerto", "Ve directo a Salida y cobra tu ingreso portuario.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("car60_cc2", CardDeckType.COMMUNITY_CHEST, "Temporada alta en Morrocoy", "Tus cayos están llenos. Cobra 200 arepas.", CardActionType.COLLECT_BANK, amount = 200),
        GameCard("car60_cc3", CardDeckType.COMMUNITY_CHEST, "Reparación de lancha", "Paga 60 arepas por repuestos fuera de borda.", CardActionType.PAY_BANK, amount = 60),
        GameCard("car60_cc4", CardDeckType.COMMUNITY_CHEST, "Tour de buceo", "Cobra 60 arepas por excursión submarina.", CardActionType.COLLECT_BANK, amount = 60),
        GameCard("car60_cc5", CardDeckType.COMMUNITY_CHEST, "Sal de El Helicoide Gratis", "Guarda esta carta de liberación para El Helicoide.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("car60_cc6", CardDeckType.COMMUNITY_CHEST, "Retención en aduana", "Irregularidad portuaria: ve directo a El Helicoide.", CardActionType.GO_TO_JAIL),
        GameCard("car60_cc7", CardDeckType.COMMUNITY_CHEST, "Alquiler de toldos", "Cobra 45 arepas a cada jugador por día de playa.", CardActionType.COLLECT_FROM_ALL, amount = 45),
        GameCard("car60_cc8", CardDeckType.COMMUNITY_CHEST, "Bono de Puerto Libre", "Cobra 110 arepas en ganancias comerciales.", CardActionType.COLLECT_BANK, amount = 110),
        GameCard("car60_cc9", CardDeckType.COMMUNITY_CHEST, "Salvoconducto de Aduana", "Guarda esta exoneración de Alcabala en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.ALCABALA_EXEMPTION),
        GameCard("car60_cc10", CardDeckType.COMMUNITY_CHEST, "Festival de Pescado Frito", "Cada jugador aporta 15 arepas a tu festejo.", CardActionType.COLLECT_FROM_ALL, amount = 15),
        GameCard("car60_cc11", CardDeckType.COMMUNITY_CHEST, "Seguro marítimo", "Vence tu póliza naval. Cobra 100 arepas.", CardActionType.COLLECT_BANK, amount = 100),
        GameCard("car60_cc12", CardDeckType.COMMUNITY_CHEST, "Desalinizadora de emergencia", "Paga 90 arepas por suministro de agua.", CardActionType.PAY_BANK, amount = 90),
        GameCard("car60_cc13", CardDeckType.COMMUNITY_CHEST, "Licencia de capitán", "Paga 45 arepas de renovación.", CardActionType.PAY_BANK, amount = 45),
        GameCard("car60_cc14", CardDeckType.COMMUNITY_CHEST, "Escudo de Posadero (50%)", "Guarda este escudo para reducir un alquiler al 50%.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.RENT_DISCOUNT_SHIELD),
        GameCard("car60_cc15", CardDeckType.COMMUNITY_CHEST, "Impermeabilización costera", "Paga 35 por casa y 110 por hotel.", CardActionType.REPAIRS, perHouseCost = 35, perHotelCost = 110),
        GameCard("car60_cc16", CardDeckType.COMMUNITY_CHEST, "Artesanía de Margarita", "Vendes collares de perlas por 25 arepas.", CardActionType.COLLECT_BANK, amount = 25)
    )

    private val venezuela80ChanceCards: List<GameCard> = listOf(
        GameCard("ven80_ch1", CardDeckType.CHANCE, "Ruta directa a Salida", "Vuelve a Salida y cobra tu salario municipal.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("ven80_ch2", CardDeckType.CHANCE, "Parada obligatoria en Anaco", "Viaja por carretera hasta la ciudad gasífera de Anaco.", CardActionType.MOVE_TO, targetTile = 9),
        GameCard("ven80_ch3", CardDeckType.CHANCE, "Cumbre en Caracas", "Avanza directo a la capital Caracas.", CardActionType.MOVE_TO, targetTile = 79),
        GameCard("ven80_ch4", CardDeckType.CHANCE, "Corredor Industrial Valencia", "Avanza hacia Valencia pasando por el centro.", CardActionType.MOVE_TO, targetTile = 52),
        GameCard("ven80_ch5", CardDeckType.CHANCE, "Metro o tren más cercano", "Toma el sistema ferroviario más próximo.", CardActionType.NEAREST_RAILROAD),
        GameCard("ven80_ch6", CardDeckType.CHANCE, "Servicio urbano más cercano", "Dirígete a Corpoelec o Hidrocentro más cercano.", CardActionType.NEAREST_UTILITY),
        GameCard("ven80_ch7", CardDeckType.CHANCE, "Feria de Barquisimeto", "Tu stand musical triunfa. Recibe 80 arepas.", CardActionType.COLLECT_BANK, amount = 80),
        GameCard("ven80_ch8", CardDeckType.CHANCE, "Sal de El Helicoide Gratis", "Conserva este salvoconducto para salir gratis de El Helicoide.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("ven80_ch9", CardDeckType.CHANCE, "Desvío por obras viales", "Retrocede 4 casillas por trabajos en la autopista.", CardActionType.MOVE_BACK, amount = 4),
        GameCard("ven80_ch10", CardDeckType.CHANCE, "Control de la GNB", "Traslado inmediato a El Helicoide sin pasar por Salida.", CardActionType.GO_TO_JAIL),
        GameCard("ven80_ch11", CardDeckType.CHANCE, "Asfaltado municipal", "Paga 25 arepas por casa y 100 por hotel en tus ciudades.", CardActionType.REPAIRS, perHouseCost = 25, perHotelCost = 100),
        GameCard("ven80_ch12", CardDeckType.CHANCE, "Peaje en la ARC", "Paga 20 arepas en el peaje regional.", CardActionType.PAY_BANK, amount = 20),
        GameCard("ven80_ch13", CardDeckType.CHANCE, "Trasbordo Metro de Caracas", "Avanza al Metro de Caracas.", CardActionType.MOVE_TO, targetTile = 10),
        GameCard("ven80_ch14", CardDeckType.CHANCE, "Convención nacional", "Patrocinas a cada alcalde rival con 50 arepas.", CardActionType.PAY_ALL_PLAYERS, amount = 50),
        GameCard("ven80_ch15", CardDeckType.CHANCE, "Autobús Expreso (+3)", "Guarda este Tiquete Expreso en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.EXPRESS_BOOST),
        GameCard("ven80_ch16", CardDeckType.CHANCE, "Bono de Gas Anaco (+150)", "Guarda este bono de 150 arepas para usarlo cuando gustes.", CardActionType.COLLECT_INVENTORY_CARD, amount = 150, inventoryCardType = InventoryCardType.PETROL_BONUS)
    )

    private val venezuela80ChestCards: List<GameCard> = listOf(
        GameCard("ven80_cc1", CardDeckType.COMMUNITY_CHEST, "Inauguración en Salida", "Ve a Salida y cobra tu bono urbano.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("ven80_cc2", CardDeckType.COMMUNITY_CHEST, "Recaudación regional favorable", "Cobra 200 arepas por superávit municipal.", CardActionType.COLLECT_BANK, amount = 200),
        GameCard("ven80_cc3", CardDeckType.COMMUNITY_CHEST, "Mantenimiento eléctrico", "Paga 55 arepas de servicio comercial.", CardActionType.PAY_BANK, amount = 55),
        GameCard("ven80_cc4", CardDeckType.COMMUNITY_CHEST, "Mercado de Barquisimeto", "Tus ventas agrícolas suman 65 arepas.", CardActionType.COLLECT_BANK, amount = 65),
        GameCard("ven80_cc5", CardDeckType.COMMUNITY_CHEST, "Sal de El Helicoide Gratis", "Guarda esta carta en tu inventario para salir de El Helicoide.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("ven80_cc6", CardDeckType.COMMUNITY_CHEST, "Inspección de la GNB", "Debes presentarte en El Helicoide sin cobrar Salida.", CardActionType.GO_TO_JAIL),
        GameCard("ven80_cc7", CardDeckType.COMMUNITY_CHEST, "Festival de la Chinita", "Cada jugador paga 45 arepas por entradas.", CardActionType.COLLECT_FROM_ALL, amount = 45),
        GameCard("ven80_cc8", CardDeckType.COMMUNITY_CHEST, "Impuesto devuelto", "El tesoro urbano te reintegra 120 arepas.", CardActionType.COLLECT_BANK, amount = 120),
        GameCard("ven80_cc9", CardDeckType.COMMUNITY_CHEST, "Salvoconducto Interurbano", "Guarda esta carta para exonerar tu próxima Alcabala.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.ALCABALA_EXEMPTION),
        GameCard("ven80_cc10", CardDeckType.COMMUNITY_CHEST, "Arepazo en Maracaibo", "Cobra 20 arepas de cada jugador por el convite.", CardActionType.COLLECT_FROM_ALL, amount = 20),
        GameCard("ven80_cc11", CardDeckType.COMMUNITY_CHEST, "Póliza de comercio", "Tu fondo vence hoy. Cobra 100 arepas.", CardActionType.COLLECT_BANK, amount = 100),
        GameCard("ven80_cc12", CardDeckType.COMMUNITY_CHEST, "Clínica metropolitana", "Paga 100 arepas por cobertura médica.", CardActionType.PAY_BANK, amount = 100),
        GameCard("ven80_cc13", CardDeckType.COMMUNITY_CHEST, "Permiso de construcción", "Paga 50 arepas por trámites de obra.", CardActionType.PAY_BANK, amount = 50),
        GameCard("ven80_cc14", CardDeckType.COMMUNITY_CHEST, "Escudo de Inquilino (50%)", "Guarda este escudo en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.RENT_DISCOUNT_SHIELD),
        GameCard("ven80_cc15", CardDeckType.COMMUNITY_CHEST, "Mejora de fachadas", "Paga 35 por casa y 115 por hotel.", CardActionType.REPAIRS, perHouseCost = 35, perHotelCost = 115),
        GameCard("ven80_cc16", CardDeckType.COMMUNITY_CHEST, "Premio gastronómico", "Tu arepera ganó mención de honor: cobra 30 arepas.", CardActionType.COLLECT_BANK, amount = 30)
    )

    private val andes100ChanceCards: List<GameCard> = listOf(
        GameCard("and100_ch1", CardDeckType.CHANCE, "Descenso a la Salida", "Vuelve a Salida y cobra tu jornal de ruta.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("and100_ch2", CardDeckType.CHANCE, "Subida al Mukumbarí", "Sube directo al Teleférico Mukumbarí.", CardActionType.MOVE_TO, targetTile = 10),
        GameCard("and100_ch3", CardDeckType.CHANCE, "Ruta hacia Mérida", "Viaja hasta la ciudad estudiantil de Mérida.", CardActionType.MOVE_TO, targetTile = 74),
        GameCard("and100_ch4", CardDeckType.CHANCE, "Feria de San Cristóbal", "Avanza hasta el remate andino en San Cristóbal.", CardActionType.MOVE_TO, targetTile = 99),
        GameCard("and100_ch5", CardDeckType.CHANCE, "Estación o teleférico cercano", "Avanza al transporte más cercano.", CardActionType.NEAREST_RAILROAD),
        GameCard("and100_ch6", CardDeckType.CHANCE, "Servicio de montaña cercano", "Avanza al servicio más próximo.", CardActionType.NEAREST_UTILITY),
        GameCard("and100_ch7", CardDeckType.CHANCE, "Cosecha de café y queso", "Vendes tu producción llanera-andina por 90 arepas.", CardActionType.COLLECT_BANK, amount = 90),
        GameCard("and100_ch8", CardDeckType.CHANCE, "Sal de El Helicoide Gratis", "Guarda este pase andino para quedar en libertad.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("and100_ch9", CardDeckType.CHANCE, "Neblina en el páramo", "Retrocede 3 casillas por visibilidad reducida.", CardActionType.MOVE_BACK, amount = 3),
        GameCard("and100_ch10", CardDeckType.CHANCE, "Alcabala de la GNB", "Detención preventiva: ve directo a El Helicoide.", CardActionType.GO_TO_JAIL),
        GameCard("and100_ch11", CardDeckType.CHANCE, "Techos de teja y cercas", "Paga 25 arepas por casa y 100 por hotel.", CardActionType.REPAIRS, perHouseCost = 25, perHotelCost = 100),
        GameCard("and100_ch12", CardDeckType.CHANCE, "Peaje trasandino", "Paga 25 arepas por paso de montaña.", CardActionType.PAY_BANK, amount = 25),
        GameCard("and100_ch13", CardDeckType.CHANCE, "Conexión con Anaco", "Avanza por las sabanas hasta Anaco.", CardActionType.MOVE_TO, targetTile = 28),
        GameCard("and100_ch14", CardDeckType.CHANCE, "Parranda llanera", "Paga 40 arepas a cada jugador por la música en vivo.", CardActionType.PAY_ALL_PLAYERS, amount = 40),
        GameCard("and100_ch15", CardDeckType.CHANCE, "Cabalgata Expreso (+3)", "Guarda este Tiquete Expreso en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.EXPRESS_BOOST),
        GameCard("and100_ch16", CardDeckType.CHANCE, "Bono Agrícola y Petrolero (+150)", "Guarda este bono de 150 arepas en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, amount = 150, inventoryCardType = InventoryCardType.PETROL_BONUS)
    )

    private val andes100ChestCards: List<GameCard> = listOf(
        GameCard("and100_cc1", CardDeckType.COMMUNITY_CHEST, "Amanecer en la Salida", "Avanza a Salida y cobra tu ingreso.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("and100_cc2", CardDeckType.COMMUNITY_CHEST, "Exportación de cacao andino", "Recibes 200 arepas por ventas de altura.", CardActionType.COLLECT_BANK, amount = 200),
        GameCard("and100_cc3", CardDeckType.COMMUNITY_CHEST, "Calefacción en Mucuchíes", "Paga 50 arepas por suministro térmico.", CardActionType.PAY_BANK, amount = 50),
        GameCard("and100_cc4", CardDeckType.COMMUNITY_CHEST, "Venta de fresas con crema", "Cobra 60 arepas en tu parada turística.", CardActionType.COLLECT_BANK, amount = 60),
        GameCard("and100_cc5", CardDeckType.COMMUNITY_CHEST, "Sal de El Helicoide Gratis", "Conserva esta carta para salir gratis de El Helicoide.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("and100_cc6", CardDeckType.COMMUNITY_CHEST, "Retén en la vía", "La GNB te envía directo a El Helicoide.", CardActionType.GO_TO_JAIL),
        GameCard("and100_cc7", CardDeckType.COMMUNITY_CHEST, "Festival del Joropo", "Cobra 50 arepas a cada jugador por palcos.", CardActionType.COLLECT_FROM_ALL, amount = 50),
        GameCard("and100_cc8", CardDeckType.COMMUNITY_CHEST, "Subsidio de cosecha", "Cobra 110 arepas del fondo agrícola.", CardActionType.COLLECT_BANK, amount = 110),
        GameCard("and100_cc9", CardDeckType.COMMUNITY_CHEST, "Salvoconducto del Páramo", "Guarda esta carta para exonerar una Alcabala.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.ALCABALA_EXEMPTION),
        GameCard("and100_cc10", CardDeckType.COMMUNITY_CHEST, "Queso de mano y arepas", "Cada jugador te paga 15 arepas por la merienda.", CardActionType.COLLECT_FROM_ALL, amount = 15),
        GameCard("and100_cc11", CardDeckType.COMMUNITY_CHEST, "Fondo de cooperativa", "Tu ahorro anual entrega 100 arepas.", CardActionType.COLLECT_BANK, amount = 100),
        GameCard("and100_cc12", CardDeckType.COMMUNITY_CHEST, "Veterinario del hato", "Paga 95 arepas en el llano.", CardActionType.PAY_BANK, amount = 95),
        GameCard("and100_cc13", CardDeckType.COMMUNITY_CHEST, "Flete de mulas y carga", "Paga 45 arepas de transporte.", CardActionType.PAY_BANK, amount = 45),
        GameCard("and100_cc14", CardDeckType.COMMUNITY_CHEST, "Escudo de Posada Andina (50%)", "Guarda este escudo en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.RENT_DISCOUNT_SHIELD),
        GameCard("and100_cc15", CardDeckType.COMMUNITY_CHEST, "Refuerzo contra heladas", "Paga 35 por casa y 115 por hotel.", CardActionType.REPAIRS, perHouseCost = 35, perHotelCost = 115),
        GameCard("and100_cc16", CardDeckType.COMMUNITY_CHEST, "Concurso de coplas", "Ganas 30 arepas en el atardecer llanero.", CardActionType.COLLECT_BANK, amount = 30)
    )

    private val petrolero120ChanceCards: List<GameCard> = listOf(
        GameCard("pet120_ch1", CardDeckType.CHANCE, "Cambio de guardia en Salida", "Vuelve a Salida y cobra tu ingreso.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("pet120_ch2", CardDeckType.CHANCE, "Inspección gasífera en Anaco", "Avanza directo a los campos de Anaco.", CardActionType.MOVE_TO, targetTile = 13),
        GameCard("pet120_ch3", CardDeckType.CHANCE, "Embarque en Terminal José", "Ve hasta el Terminal Petrolero José.", CardActionType.MOVE_TO, targetTile = 42),
        GameCard("pet120_ch4", CardDeckType.CHANCE, "Junta en Sede Caracas", "Avanza a la torre principal en Caracas.", CardActionType.MOVE_TO, targetTile = 119),
        GameCard("pet120_ch5", CardDeckType.CHANCE, "Oleoducto o terminal cercano", "Avanza al nodo de transporte más próximo.", CardActionType.NEAREST_RAILROAD),
        GameCard("pet120_ch6", CardDeckType.CHANCE, "Planta eléctrica o gas cercana", "Avanza al servicio energético más cercano.", CardActionType.NEAREST_UTILITY),
        GameCard("pet120_ch7", CardDeckType.CHANCE, "Barriles extra en la Faja", "El alza de producción te da 100 arepas.", CardActionType.COLLECT_BANK, amount = 100),
        GameCard("pet120_ch8", CardDeckType.CHANCE, "Sal de El Helicoide Gratis", "Guarda este salvoconducto operativo en tu inventario.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("pet120_ch9", CardDeckType.CHANCE, "Parada de mantenimiento", "Retrocede 3 casillas por revisión de válvulas.", CardActionType.MOVE_BACK, amount = 3),
        GameCard("pet120_ch10", CardDeckType.CHANCE, "Auditoría de seguridad", "La GNB te escolta directo a El Helicoide.", CardActionType.GO_TO_JAIL),
        GameCard("pet120_ch11", CardDeckType.CHANCE, "Calibración de taladros", "Paga 30 por casa y 110 por hotel.", CardActionType.REPAIRS, perHouseCost = 30, perHotelCost = 110),
        GameCard("pet120_ch12", CardDeckType.CHANCE, "Tasa de oleoducto", "Paga 30 arepas de peaje energético.", CardActionType.PAY_BANK, amount = 30),
        GameCard("pet120_ch13", CardDeckType.CHANCE, "Visita a Refinería Cardón", "Avanza directo al complejo de Cardón.", CardActionType.MOVE_TO, targetTile = 61),
        GameCard("pet120_ch14", CardDeckType.CHANCE, "Regalía compartida", "Paga 50 arepas a cada socio en la mesa.", CardActionType.PAY_ALL_PLAYERS, amount = 50),
        GameCard("pet120_ch15", CardDeckType.CHANCE, "Impulso de Turbina (+3)", "Guarda este Tiquete Expreso para avanzar 3 casillas.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.EXPRESS_BOOST),
        GameCard("pet120_ch16", CardDeckType.CHANCE, "Bono Petrolero (+150)", "Guarda este bono de 150 arepas en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, amount = 150, inventoryCardType = InventoryCardType.PETROL_BONUS)
    )

    private val petrolero120ChestCards: List<GameCard> = listOf(
        GameCard("pet120_cc1", CardDeckType.COMMUNITY_CHEST, "Relevo en Salida", "Ve directo a Salida y cobra tu bono.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("pet120_cc2", CardDeckType.COMMUNITY_CHEST, "Exportación de crudo", "Cobra 220 arepas por buque cargado.", CardActionType.COLLECT_BANK, amount = 220),
        GameCard("pet120_cc3", CardDeckType.COMMUNITY_CHEST, "Repuestos de refinería", "Paga 60 arepas en suministros.", CardActionType.PAY_BANK, amount = 60),
        GameCard("pet120_cc4", CardDeckType.COMMUNITY_CHEST, "Contrato de gas industrial", "Recibes 80 arepas de regalía.", CardActionType.COLLECT_BANK, amount = 80),
        GameCard("pet120_cc5", CardDeckType.COMMUNITY_CHEST, "Sal de El Helicoide Gratis", "Guarda esta carta de liberación en tu inventario.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("pet120_cc6", CardDeckType.COMMUNITY_CHEST, "Citación de la GNB", "Traslado inmediato a El Helicoide sin pasar por Salida.", CardActionType.GO_TO_JAIL),
        GameCard("pet120_cc7", CardDeckType.COMMUNITY_CHEST, "Concesión compartida", "Cobra 50 arepas a cada jugador por uso de ductos.", CardActionType.COLLECT_FROM_ALL, amount = 50),
        GameCard("pet120_cc8", CardDeckType.COMMUNITY_CHEST, "Dividendo petroquímico", "El complejo de El Tablazo reparte 125 arepas.", CardActionType.COLLECT_BANK, amount = 125),
        GameCard("pet120_cc9", CardDeckType.COMMUNITY_CHEST, "Salvoconducto Energético", "Guarda esta exoneración de Alcabala en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.ALCABALA_EXEMPTION),
        GameCard("pet120_cc10", CardDeckType.COMMUNITY_CHEST, "Prima de perforación", "Cobra 20 arepas de cada rival.", CardActionType.COLLECT_FROM_ALL, amount = 20),
        GameCard("pet120_cc11", CardDeckType.COMMUNITY_CHEST, "Fondo de seguridad industrial", "Recibes 100 arepas por cero accidentes.", CardActionType.COLLECT_BANK, amount = 100),
        GameCard("pet120_cc12", CardDeckType.COMMUNITY_CHEST, "Limpieza ambiental", "Paga 100 arepas de mitigación.", CardActionType.PAY_BANK, amount = 100),
        GameCard("pet120_cc13", CardDeckType.COMMUNITY_CHEST, "Certificación técnica", "Paga 50 arepas de inspección.", CardActionType.PAY_BANK, amount = 50),
        GameCard("pet120_cc14", CardDeckType.COMMUNITY_CHEST, "Escudo de Concesión (50%)", "Guarda este escudo para reducir un alquiler a la mitad.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.RENT_DISCOUNT_SHIELD),
        GameCard("pet120_cc15", CardDeckType.COMMUNITY_CHEST, "Mantenimiento de plantas", "Paga 40 por casa y 120 por hotel.", CardActionType.REPAIRS, perHouseCost = 40, perHotelCost = 120),
        GameCard("pet120_cc16", CardDeckType.COMMUNITY_CHEST, "Reciclaje de acero", "Cobra 35 arepas en chatarra industrial.", CardActionType.COLLECT_BANK, amount = 35)
    )

    private val mega150ChanceCards: List<GameCard> = listOf(
        GameCard("meg150_ch1", CardDeckType.CHANCE, "Gran Circuito a Salida", "Vuelve a Salida y cobra tu salario.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("meg150_ch2", CardDeckType.CHANCE, "Expedición al Salto Ángel", "Vuela directo sobre Canaima hasta el Salto Ángel.", CardActionType.MOVE_TO, targetTile = 41),
        GameCard("meg150_ch3", CardDeckType.CHANCE, "Corazón de Anaco", "Avanza directo a la faja gasífera de Anaco.", CardActionType.MOVE_TO, targetTile = 13),
        GameCard("meg150_ch4", CardDeckType.CHANCE, "Cierre en Centro Banaven", "Avanza hasta la élite financiera de Banaven.", CardActionType.MOVE_TO, targetTile = 149),
        GameCard("meg150_ch5", CardDeckType.CHANCE, "Transporte nacional cercano", "Avanza al metro, tren o teleférico más cercano.", CardActionType.NEAREST_RAILROAD),
        GameCard("meg150_ch6", CardDeckType.CHANCE, "Servicio estratégico cercano", "Avanza a Corpoelec, Hidrocentro, Cantv o Pdvsa Gas.", CardActionType.NEAREST_UTILITY),
        GameCard("meg150_ch7", CardDeckType.CHANCE, "Turismo en Canaima", "Recibes 120 arepas en reservas hoteleras.", CardActionType.COLLECT_BANK, amount = 120),
        GameCard("meg150_ch8", CardDeckType.CHANCE, "Sal de El Helicoide Gratis", "Conserva esta carta en tu inventario para quedar libre.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("meg150_ch9", CardDeckType.CHANCE, "Retraso en la autopista", "Retrocede 4 casillas en el circuito.", CardActionType.MOVE_BACK, amount = 4),
        GameCard("meg150_ch10", CardDeckType.CHANCE, "Operativo nacional GNB", "Ve directo a El Helicoide sin cobrar Salida.", CardActionType.GO_TO_JAIL),
        GameCard("meg150_ch11", CardDeckType.CHANCE, "Plan Nacional de Obras", "Paga 30 por casa y 115 por hotel.", CardActionType.REPAIRS, perHouseCost = 30, perHotelCost = 115),
        GameCard("meg150_ch12", CardDeckType.CHANCE, "Peaje interregional", "Paga 35 arepas por tránsito largo.", CardActionType.PAY_BANK, amount = 35),
        GameCard("meg150_ch13", CardDeckType.CHANCE, "Subida al Warairarepano", "Avanza hasta el Teleférico Warairarepano.", CardActionType.MOVE_TO, targetTile = 133),
        GameCard("meg150_ch14", CardDeckType.CHANCE, "Cumbre de 12 magnates", "Paga 50 arepas a cada jugador activo.", CardActionType.PAY_ALL_PLAYERS, amount = 50),
        GameCard("meg150_ch15", CardDeckType.CHANCE, "Vuelo Charter (+3)", "Guarda este Tiquete Expreso en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.EXPRESS_BOOST),
        GameCard("meg150_ch16", CardDeckType.CHANCE, "Mega Bono Petrolero (+150)", "Guarda este bono de 150 arepas en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, amount = 150, inventoryCardType = InventoryCardType.PETROL_BONUS)
    )

    private val mega150ChestCards: List<GameCard> = listOf(
        GameCard("meg150_cc1", CardDeckType.COMMUNITY_CHEST, "Meta en Salida", "Ve directo a Salida y cobra tu pago.", CardActionType.MOVE_TO, targetTile = 0),
        GameCard("meg150_cc2", CardDeckType.COMMUNITY_CHEST, "Superávit del Circuito", "El banco liquida 250 arepas a tu favor.", CardActionType.COLLECT_BANK, amount = 250),
        GameCard("meg150_cc3", CardDeckType.COMMUNITY_CHEST, "Factura de telecomunicaciones", "Paga 60 arepas por red de fibra.", CardActionType.PAY_BANK, amount = 60),
        GameCard("meg150_cc4", CardDeckType.COMMUNITY_CHEST, "Venta de paquetes turísticos", "Recibes 90 arepas de agencias.", CardActionType.COLLECT_BANK, amount = 90),
        GameCard("meg150_cc5", CardDeckType.COMMUNITY_CHEST, "Sal de El Helicoide Gratis", "Guarda esta carta de liberación en tu inventario.", CardActionType.GET_OUT_OF_JAIL_FREE, inventoryCardType = InventoryCardType.GET_OUT_OF_JAIL_FREE),
        GameCard("meg150_cc6", CardDeckType.COMMUNITY_CHEST, "Control de la GNB", "Traslado inmediato a El Helicoide sin pasar por Salida.", CardActionType.GO_TO_JAIL),
        GameCard("meg150_cc7", CardDeckType.COMMUNITY_CHEST, "Gala en el Teresa Carreño", "Cobra 50 arepas a cada jugador por butacas.", CardActionType.COLLECT_FROM_ALL, amount = 50),
        GameCard("meg150_cc8", CardDeckType.COMMUNITY_CHEST, "Fondo turístico nacional", "Recibes 140 arepas del consorcio.", CardActionType.COLLECT_BANK, amount = 140),
        GameCard("meg150_cc9", CardDeckType.COMMUNITY_CHEST, "Salvoconducto Nacional", "Guarda esta exoneración de Alcabala en tu inventario.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.ALCABALA_EXEMPTION),
        GameCard("meg150_cc10", CardDeckType.COMMUNITY_CHEST, "Brindis en Canaima", "Cada jugador aporta 20 arepas.", CardActionType.COLLECT_FROM_ALL, amount = 20),
        GameCard("meg150_cc11", CardDeckType.COMMUNITY_CHEST, "Fondo patrimonial", "Vence tu certificado por 120 arepas.", CardActionType.COLLECT_BANK, amount = 120),
        GameCard("meg150_cc12", CardDeckType.COMMUNITY_CHEST, "Renovación hotelera", "Paga 110 arepas de equipamiento.", CardActionType.PAY_BANK, amount = 110),
        GameCard("meg150_cc13", CardDeckType.COMMUNITY_CHEST, "Tasas aeroportuarias", "Paga 55 arepas de embarque.", CardActionType.PAY_BANK, amount = 55),
        GameCard("meg150_cc14", CardDeckType.COMMUNITY_CHEST, "Escudo de Inquilino (50%)", "Guarda este escudo para reducir a la mitad un alquiler.", CardActionType.COLLECT_INVENTORY_CARD, inventoryCardType = InventoryCardType.RENT_DISCOUNT_SHIELD),
        GameCard("meg150_cc15", CardDeckType.COMMUNITY_CHEST, "Conservación monumental", "Paga 40 por casa y 120 por hotel.", CardActionType.REPAIRS, perHouseCost = 40, perHotelCost = 120),
        GameCard("meg150_cc16", CardDeckType.COMMUNITY_CHEST, "Premio de arquitectura", "Ganas 40 arepas por tus bulevares.", CardActionType.COLLECT_BANK, amount = 40)
    )

    fun chanceCardsFor(theme: BoardTheme): List<GameCard> = when (theme) {
        BoardTheme.CLASSIC_40 -> chanceCards
        BoardTheme.CARIBE_60 -> caribe60ChanceCards
        BoardTheme.VENEZUELA_80 -> venezuela80ChanceCards
        BoardTheme.ANDES_LLANOS_100 -> andes100ChanceCards
        BoardTheme.PETROLERO_120 -> petrolero120ChanceCards
        BoardTheme.MEGA_150 -> mega150ChanceCards
    }

    fun communityChestCardsFor(theme: BoardTheme): List<GameCard> = when (theme) {
        BoardTheme.CLASSIC_40 -> communityChestCards
        BoardTheme.CARIBE_60 -> caribe60ChestCards
        BoardTheme.VENEZUELA_80 -> venezuela80ChestCards
        BoardTheme.ANDES_LLANOS_100 -> andes100ChestCards
        BoardTheme.PETROLERO_120 -> petrolero120ChestCards
        BoardTheme.MEGA_150 -> mega150ChestCards
    }

    private val allDecksCombined: List<GameCard> by lazy {
        chanceCards + communityChestCards +
            caribe60ChanceCards + caribe60ChestCards +
            venezuela80ChanceCards + venezuela80ChestCards +
            andes100ChanceCards + andes100ChestCards +
            petrolero120ChanceCards + petrolero120ChestCards +
            mega150ChanceCards + mega150ChestCards
    }

    fun findCardById(cardId: String, theme: BoardTheme? = null): GameCard? {
        if (theme != null) {
            (chanceCardsFor(theme) + communityChestCardsFor(theme))
                .firstOrNull { it.id == cardId }
                ?.let { return it }
        }
        return allDecksCombined.firstOrNull { it.id == cardId }
    }
}
