package com.serclaude.arcadelpacto;

/** Palabras, pistas y nombres para los juegos. */
final class Banco {
    static final String[][] TEMAS = {
        {"Patriarcas y madres", "ABRAHAM", "SARA", "ISAAC", "REBECA", "JACOB", "RAQUEL", "LIA", "JOSE"},
        {"Apóstoles", "PEDRO", "ANDRES", "SANTIAGO", "JUAN", "FELIPE", "MATEO", "TOMAS", "SIMON", "JUDAS"},
        {"Profetas", "ISAIAS", "JEREMIAS", "EZEQUIEL", "DANIEL", "OSEAS", "AMOS", "JONAS", "ELIAS", "ELISEO"},
        {"Mujeres de la Biblia", "EVA", "MARIA", "RUT", "ESTER", "JUDIT", "DEBORA", "ANA", "MARTA", "ISABEL"},
        {"Lugares santos", "BELEN", "NAZARET", "JERUSALEN", "GALILEA", "JORDAN", "SINAI", "EGIPTO", "CANAAN"},
        {"Vida de Jesús", "PESEBRE", "BAUTISMO", "PARABOLA", "MILAGRO", "CENA", "CRUZ", "SEPULCRO", "PASCUA"},
        {"La creación", "LUZ", "CIELO", "TIERRA", "MARES", "SOL", "LUNA", "PECES", "AVES", "HOMBRE"},
        {"Reyes de Israel", "SAUL", "DAVID", "SALOMON", "ROBOAM", "ACAB", "JOSIAS", "EZEQUIAS", "JEHU"},
        {"Virtudes", "FE", "ESPERANZA", "CARIDAD", "PAZ", "GOZO", "PACIENCIA", "BONDAD", "HUMILDAD"},
        {"Parábolas", "SEMBRADOR", "MOSTAZA", "OVEJA", "PERLA", "TESORO", "TALENTOS", "LEVADURA", "VIÑA"},
        {"Libros", "GENESIS", "EXODO", "SALMOS", "TOBIAS", "MATEO", "MARCOS", "LUCAS", "HECHOS", "ROMANOS"},
    };

    static final String[][] CRUCIGRAMA = {
        {"Caín", "Mató a su hermano"}, {"Abel", "Pastor, hijo de Adán"}, {"Sara", "Esposa de Abraham"},
        {"Rebeca", "Esposa de Isaac"}, {"Esaú", "Vendió su primogenitura"}, {"Raquel", "Esposa amada de Jacob"},
        {"Faraón", "Rey de Egipto"}, {"Goliat", "Gigante filisteo"}, {"Dalila", "Descubrió el secreto de Sansón"},
        {"Eliseo", "Sucesor de Elías"}, {"Isaías", "Profeta que anunció al Emmanuel"},
        {"Tobías", "Lo acompañó el ángel Rafael"}, {"Judit", "Venció a Holofernes"},
        {"Gabriel", "Ángel que anunció a María"}, {"Isabel", "Madre de Juan el Bautista"},
        {"Herodes", "Rey cuando nació Jesús"}, {"Pilato", "Gobernador que se lavó las manos"},
        {"Marta", "Hermana de Lázaro, muy atareada"}, {"Esteban", "Primer mártir"},
        {"Lucas", "Médico y evangelista"}, {"Marcos", "Autor del Evangelio más corto"},
        {"Juan", "El discípulo amado"}, {"Andrés", "Hermano de Pedro"}, {"Caná", "Primer milagro, en unas bodas"},
        {"Galilea", "Región del mar donde llamó a pescadores"}, {"Edén", "Jardín del principio"},
        {"Babel", "Torre de la confusión de lenguas"}, {"Cruz", "En ella murió Jesús"},
        {"Adán", "Primer hombre"}, {"Eva", "Madre de todos los vivientes"},
        {"Noé", "Construyó el arca del diluvio"}, {"Abraham", "Padre de los creyentes"},
        {"Isaac", "Hijo de la promesa de Abraham y Sara"}, {"Jacob", "Recibió el nombre de Israel"},
        {"José", "Vendido por sus hermanos, gobernó en Egipto"}, {"Moisés", "Sacó al pueblo de Egipto"},
        {"Aarón", "Hermano de Moisés y primer sumo sacerdote"}, {"Josué", "Entró en la tierra prometida"},
        {"Sansón", "Juez de gran fuerza"}, {"Samuel", "Profeta que ungió a David"},
        {"Saúl", "Primer rey de Israel"}, {"David", "Venció a Goliat"},
        {"Salomón", "Rey sabio que construyó el templo"}, {"Elías", "Profeta llevado al cielo en un torbellino"},
        {"Jonás", "Estuvo tres días en un gran pez"}, {"Daniel", "Sobrevivió en el foso de los leones"},
        {"Rut", "Moabita fiel a su suegra Noemí"}, {"Ester", "Reina que salvó a su pueblo"},
        {"Job", "Modelo de paciencia"}, {"María", "Madre de Jesús"},
        {"Belén", "Ciudad donde nació Jesús"}, {"Nazaret", "Pueblo donde creció Jesús"},
        {"Jordán", "Río donde Jesús fue bautizado"}, {"Pedro", "La roca; negó tres veces"},
        {"Judas", "Entregó a Jesús"}, {"Tomás", "Quiso tocar las llagas para creer"},
        {"Pablo", "Apóstol de los gentiles"}, {"Mateo", "Cobrador de impuestos y evangelista"},
        {"Lázaro", "Jesús lo resucitó en Betania"}, {"Zaqueo", "Subió a un árbol para ver a Jesús"},
        {"Sinaí", "Monte de los mandamientos"}, {"Maná", "Alimento del desierto"},
    };

    static final String[][] PAREJAS = {
        {"Noé", "El diluvio"}, {"Moisés", "Las tablas"}, {"David", "La honda"}, {"Jonás", "El gran pez"},
        {"Daniel", "Los leones"}, {"Sansón", "La fuerza"}, {"Salomón", "La sabiduría"}, {"José", "Los sueños"},
        {"Pedro", "Las llaves"}, {"Zaqueo", "El árbol"}, {"Elías", "El carro de fuego"}, {"Eva", "El Edén"},
        {"Abraham", "Las estrellas"}, {"Jacob", "La escalera"}, {"Pablo", "Damasco"}, {"Judas", "Las monedas"},
    };

    /** libro, capítulo y versículo (numeración católica) */
    static final String[] CLAVES = ("Gen 1 1;Exod 14 14;Lev 19 18;Num 6 24;Deut 6 5;Josh 1 9;Judg 21 24;Ruth 1 16;"
            + "1Sam 16 7;2Sam 22 2;1Kgs 3 9;2Kgs 20 5;1Chr 16 34;2Chr 7 14;Ezra 3 11;Neh 8 10;Tob 12 8;Jdt 9 16;"
            + "Esth 4 14;Job 1 21;Ps 118 105;Prov 3 5;Eccl 12 13;Song 8 7;Wis 3 1;Sir 2 6;Isa 9 6;Jer 31 33;"
            + "Lam 3 22;Bar 3 14;Ezek 36 26;Dan 6 22;Hos 6 6;Joel 2 13;Amos 5 14;Obad 1 15;Jonah 4 2;Mic 6 8;"
            + "Nah 1 7;Hab 2 4;Zeph 3 17;Hag 2 5;Zech 4 6;Mal 3 10;1Macc 3 19;2Macc 7 9;Matt 5 9;Mark 10 45;"
            + "Luke 19 10;John 14 6;Acts 1 8;Rom 8 39;1Cor 13 13;2Cor 12 9;Gal 5 14;Eph 4 5;Phil 4 4;Col 3 15;"
            + "1Thess 5 18;2Thess 3 13;1Tim 4 12;2Tim 3 16;Titus 2 11;Phlm 1 16;Heb 11 1;Jas 2 26;1Pet 3 15;"
            + "2Pet 3 9;1John 4 16;2John 1 6;3John 1 4;Jude 1 21;Rev 21 5").split(";");

    /** nombre, sílabas con la fuerte en mayúsculas */
    static final String[][] NOMBRES = {
        {"Abimelec", "a-bi-me-LEC"}, {"Arfaxad", "ar-fa-XAD"}, {"Artajerjes", "ar-ta-JER-jes"},
        {"Bartolomé", "bar-to-lo-ME"}, {"Betsabé", "bet-sa-BE"}, {"Deuteronomio", "deu-te-ro-NO-mio"},
        {"Eclesiastés", "e-cle-sias-TES"}, {"Eclesiástico", "e-cle-SIÁS-ti-co"}, {"Efesios", "e-FE-sios"},
        {"Ezequiel", "e-ze-QUIEL"}, {"Filemón", "fi-le-MÓN"}, {"Gedeón", "ge-de-ÓN"},
        {"Getsemaní", "get-se-ma-NÍ"}, {"Habacuc", "ha-ba-CUC"}, {"Jerusalén", "je-ru-sa-LÉN"},
        {"Macabeos", "ma-ca-BE-os"}, {"Malaquías", "ma-la-QUÍ-as"}, {"Matusalén", "ma-tu-sa-LÉN"},
        {"Melquisedec", "mel-qui-se-DEC"}, {"Nabucodonosor", "na-bu-co-do-no-SOR"},
        {"Nehemías", "ne-he-MÍ-as"}, {"Nicodemo", "ni-co-DE-mo"}, {"Paralipómenos", "pa-ra-li-PÓ-me-nos"},
        {"Sofonías", "so-fo-NÍ-as"}, {"Tesalonicenses", "te-sa-lo-ni-CEN-ses"}, {"Zorobabel", "zo-ro-ba-BEL"},
    };
}
