package com.capstone.fakenews.config;

import com.capstone.fakenews.entity.TrustedNewsOutlet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Curated popular news domains (hostname only). Used when DB table is empty.
 */
public final class TrustedOutletSeedData {

    private TrustedOutletSeedData() {
    }

    /**
     * Pairs: domain, display name
     */
    private static final String[][] SEEDS = {
            // Global / Western
            {"bbc.com", "BBC News"},
            {"bbc.co.uk", "BBC UK"},
            {"reuters.com", "Reuters"},
            {"apnews.com", "Associated Press"},
            {"nytimes.com", "The New York Times"},
            {"washingtonpost.com", "The Washington Post"},
            {"theguardian.com", "The Guardian"},
            {"cnn.com", "CNN"},
            {"npr.org", "NPR"},
            {"aljazeera.com", "Al Jazeera"},
            {"dw.com", "Deutsche Welle"},
            {"france24.com", "France 24"},
            {"euronews.com", "Euronews"},
            {"independent.co.uk", "The Independent"},
            {"sky.com", "Sky News"},
            {"ft.com", "Financial Times"},
            {"wsj.com", "Wall Street Journal"},
            {"bloomberg.com", "Bloomberg"},
            {"economist.com", "The Economist"},
            {"time.com", "TIME"},
            {"forbes.com", "Forbes"},
            {"usatoday.com", "USA Today"},
            {"latimes.com", "Los Angeles Times"},
            {"politico.com", "Politico"},
            {"axios.com", "Axios"},
            {"pbs.org", "PBS"},
            {"cbc.ca", "CBC News"},
            {"ctvnews.ca", "CTV News"},
            {"theglobeandmail.com", "The Globe and Mail"},
            {"abc.net.au", "ABC Australia"},
            {"smh.com.au", "Sydney Morning Herald"},
            {"straitstimes.com", "The Straits Times"},
            {"scmp.com", "South China Morning Post"},
            {"japantimes.co.jp", "Japan Times"},
            {"channelnewsasia.com", "CNA"},
            {"bnn.network", "BNN"},
            {"abcnews.go.com", "ABC News"},
            {"cbsnews.com", "CBS News"},
            {"nbcnews.com", "NBC News"},
            {"news.sky.com", "Sky News UK"},
            {"rte.ie", "RTE"},
            {"irishtimes.com", "The Irish Times"},
            {"nzherald.co.nz", "New Zealand Herald"},
            {"stuff.co.nz", "Stuff NZ"},
            {"sbs.com.au", "SBS Australia"},
            {"9news.com.au", "9News Australia"},
            {"rnz.co.nz", "RNZ"},
            {"theage.com.au", "The Age"},
            {"dpa-international.com", "DPA International"},
            {"tagesschau.de", "Tagesschau"},
            {"corriere.it", "Corriere della Sera"},
            {"repubblica.it", "La Repubblica"},
            {"elconfidencial.com", "El Confidencial"},
            {"elmundo.es", "El Mundo"},
            {"swissinfo.ch", "SWI"},
            {"aftenposten.no", "Aftenposten"},
            {"lefigaro.fr", "Le Figaro"},
            {"20minutes.fr", "20 Minutes"},
            {"rtbf.be", "RTBF"},
            {"vrt.be", "VRT"},
            {"polskieradio.pl", "Polskie Radio"},
            {"hvg.hu", "HVG Hungary"},
            {"novinky.cz", "Novinky"},
            {"aktuality.sk", "Aktuality"},
            {"err.ee", "ERR Estonia"},
            {"lsm.lv", "LSM Latvia"},
            {"lrt.lt", "LRT Lithuania"},
            {"thejakartapost.com", "The Jakarta Post"},
            {"kompas.com", "Kompas"},
            {"straitstimes.com", "The Straits Times"},
            {"malaysiakini.com", "Malaysiakini"},
            {"thestar.com.my", "The Star Malaysia"},
            {"bangkokpost.com", "Bangkok Post"},
            {"nationthailand.com", "The Nation Thailand"},
            {"philstar.com", "Philippine Star"},
            {"inquirer.net", "Inquirer"},
            {"rappler.com", "Rappler"},
            {"koreatimes.co.kr", "Korea Times"},
            {"koreaherald.com", "Korea Herald"},
            {"japantoday.com", "Japan Today"},
            {"mainichi.jp", "Mainichi"},
            {"yomiuri.co.jp", "Yomiuri"},
            {"chinadaily.com.cn", "China Daily"},
            {"globaltimes.cn", "Global Times"},
            {"taipeitimes.com", "Taipei Times"},
            {"focustaiwan.tw", "Focus Taiwan"},
            {"kathmandupost.com", "Kathmandu Post"},
            {"myrepublica.nagariknetwork.com", "My Republica"},
            {"thedailystar.net", "The Daily Star Bangladesh"},
            {"bdnews24.com", "BDNews24"},
            {"adaderana.lk", "Ada Derana"},
            {"newsfirst.lk", "News First Sri Lanka"},
            {"khaleejtimes.com", "Khaleej Times"},
            {"thenationalnews.com", "The National"},
            {"arabnews.com", "Arab News"},
            {"jordantimes.com", "Jordan Times"},
            {"allafrica.com", "AllAfrica"},
            {"mg.co.za", "Mail & Guardian"},
            {"dailymaverick.co.za", "Daily Maverick"},
            {"citizen.co.za", "The Citizen SA"},
            {"nation.africa", "Nation Africa"},
            {"monitor.co.ug", "Daily Monitor Uganda"},
            {"ghanaweb.com", "GhanaWeb"},
            {"punchng.com", "Punch Nigeria"},
            {"thisdaylive.com", "ThisDay Nigeria"},
            {"jamaicaobserver.com", "Jamaica Observer"},
            {"trinidadexpress.com", "Trinidad Express"},
            {"clarin.com", "Clarin"},
            {"lanacion.com.ar", "La Nacion Argentina"},
            {"folha.uol.com.br", "Folha"},
            {"oglobo.globo.com", "O Globo"},
            {"eltiempo.com", "El Tiempo Colombia"},
            {"elespectador.com", "El Espectador"},
            {"elcomercio.pe", "El Comercio Peru"},
            {"latercera.com", "La Tercera"},
            {"middleeasteye.net", "Middle East Eye"},
            {"haaretz.com", "Haaretz"},
            {"timesofisrael.com", "Times of Israel"},
            // India
            {"ndtv.com", "NDTV"},
            {"indiatoday.in", "India Today"},
            {"aajtak.in", "Aaj Tak"},
            {"indiatv.in", "India TV"},
            {"zeenews.india.com", "Zee News"},
            {"news18.com", "News18"},
            {"indianexpress.com", "The Indian Express"},
            {"hindustantimes.com", "Hindustan Times"},
            {"thehindu.com", "The Hindu"},
            {"timesofindia.indiatimes.com", "Times of India"},
            {"deccanchronicle.com", "Deccan Chronicle"},
            {"business-standard.com", "Business Standard"},
            {"livemint.com", "Mint"},
            {"firstpost.com", "Firstpost"},
            {"scroll.in", "Scroll.in"},
            {"thequint.com", "The Quint"},
            {"wionews.com", "WION"},
            {"abplive.com", "ABP Live"},
            {"dnaindia.com", "DNA India"},
            {"india.com", "India.com"},
            {"outlookindia.com", "Outlook India"},
            {"newindianexpress.com", "The New Indian Express"},
            {"telegraphindia.com", "The Telegraph India"},
            {"asianetnews.com", "Asianet News"},
            {"manoramaonline.com", "Manorama Online"},
            {"mathrubhumi.com", "Mathrubhumi"},
            {"sakshi.com", "Sakshi"},
            {"eenadu.net", "Eenadu"},
            {"loksatta.com", "Loksatta"},
            {"punjabkesari.in", "Punjab Kesari"},
            {"jagran.com", "Dainik Jagran"},
            {"amarujala.com", "Amar Ujala"},
            {"patrika.com", "Rajasthan Patrika"},
            {"bhaskar.com", "Dainik Bhaskar"},
            {"navbharattimes.indiatimes.com", "Navbharat Times"},
            {"hindi.news18.com", "News18 Hindi"},
            {"khabar.ndtv.com", "NDTV Khabar"},
            // Pakistan / South Asia (major English)
            {"dawn.com", "Dawn"},
            {"tribune.com.pk", "Express Tribune"},
            // UK regional
            {"telegraph.co.uk", "The Telegraph"},
            {"mirror.co.uk", "Daily Mirror"},
            {"standard.co.uk", "Evening Standard"},
            {"heraldscotland.com", "The Herald"},
            // EU
            {"ansa.it", "ANSA"},
            {"elpais.com", "El País"},
            {"spiegel.de", "Der Spiegel"},
            {"lemonde.fr", "Le Monde"},
    };

    public static List<TrustedNewsOutlet> asEntities() {
        Map<String, TrustedNewsOutlet> byDomain = new LinkedHashMap<>();
        int order = 0;
        for (String[] row : SEEDS) {
            String domain = row[0].toLowerCase(Locale.ROOT).trim();
            if (domain.isEmpty() || byDomain.containsKey(domain)) {
                continue;
            }
            byDomain.put(domain, new TrustedNewsOutlet(domain, row[1], order++));
        }
        return new ArrayList<>(byDomain.values());
    }
}
