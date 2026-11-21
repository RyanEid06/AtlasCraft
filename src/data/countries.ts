export type Continent =
  | 'Africa'
  | 'Asia'
  | 'Europe'
  | 'North America'
  | 'South America'
  | 'Oceania';

export interface Country {
  /** ISO 3166-1 numeric 3-digit string matching world-atlas TopoJSON ids */
  iso: string;
  /** ISO 3166-1 alpha-2 uppercase string matching country-flag-icons */
  code: string;
  name: string;
  capital: string;
  continent: Continent;
  subregion: string;
  lat: number;
  lon: number;
  fact: string;
}

export const CONTINENTS: Continent[] = [
  'Africa',
  'Asia',
  'Europe',
  'North America',
  'South America',
  'Oceania',
];

export const CONTINENT_BOUNDS: Record<
  Continent,
  { center: [number, number]; scale: number; label: string }
> = {
  Africa: { center: [20, 2], scale: 2.35, label: 'Africa' },
  Asia: { center: [92, 34], scale: 2.05, label: 'Asia' },
  Europe: { center: [15, 53], scale: 3.4, label: 'Europe' },
  'North America': { center: [-96, 42], scale: 2.05, label: 'North America' },
  'South America': { center: [-60, -20], scale: 2.35, label: 'South America' },
  Oceania: { center: [148, -22], scale: 2.55, label: 'Oceania' },
};

export const COUNTRIES: Country[] = [
  // ======================== AFRICA (54) ========================
  { iso: '012', code: 'DZ', name: 'Algeria', capital: 'Algiers', continent: 'Africa', subregion: 'North Africa', lat: 28.03, lon: 1.66, fact: 'The largest country in Africa and the Arab world by land area.' },
  { iso: '024', code: 'AO', name: 'Angola', capital: 'Luanda', continent: 'Africa', subregion: 'Central Africa', lat: -11.20, lon: 17.87, fact: 'Home to the Kalandula Falls, one of the largest waterfalls by volume in Africa.' },
  { iso: '204', code: 'BJ', name: 'Benin', capital: 'Porto-Novo', continent: 'Africa', subregion: 'West Africa', lat: 9.31, lon: 2.32, fact: 'Features the stilt village of Ganvie, built entirely over Lake Nokoue.' },
  { iso: '072', code: 'BW', name: 'Botswana', capital: 'Gaborone', continent: 'Africa', subregion: 'Southern Africa', lat: -22.33, lon: 24.68, fact: 'Contains the Okavango Delta, the largest inland river delta on Earth.' },
  { iso: '854', code: 'BF', name: 'Burkina Faso', capital: 'Ouagadougou', continent: 'Africa', subregion: 'West Africa', lat: 12.24, lon: -1.56, fact: 'Its name translates to "Land of Upright People".' },
  { iso: '108', code: 'BI', name: 'Burundi', capital: 'Gitega', continent: 'Africa', subregion: 'East Africa', lat: -3.37, lon: 29.92, fact: 'Borders Lake Tanganyika, the world\'s longest freshwater lake.' },
  { iso: '132', code: 'CV', name: 'Cabo Verde', capital: 'Praia', continent: 'Africa', subregion: 'West Africa', lat: 16.54, lon: -23.04, fact: 'An Atlantic archipelago of ten volcanic islands off the coast of Senegal.' },
  { iso: '120', code: 'CM', name: 'Cameroon', capital: 'Yaounde', continent: 'Africa', subregion: 'Central Africa', lat: 7.37, lon: 12.35, fact: 'Known as "Africa in miniature" for its coastal, desert, mountain, and rainforest climates.' },
  { iso: '140', code: 'CF', name: 'Central African Republic', capital: 'Bangui', continent: 'Africa', subregion: 'Central Africa', lat: 6.61, lon: 20.94, fact: 'Rich in dense equatorial rainforests that shelter lowland gorillas and forest elephants.' },
  { iso: '148', code: 'TD', name: 'Chad', capital: "N'Djamena", continent: 'Africa', subregion: 'Central Africa', lat: 15.45, lon: 18.73, fact: 'Contains the Ennedi Plateau, famous for towering sandstone arches in the Sahara.' },
  { iso: '174', code: 'KM', name: 'Comoros', capital: 'Moroni', continent: 'Africa', subregion: 'East Africa', lat: -11.65, lon: 43.33, fact: 'Called the "Perfumed Islands" for its abundant ylang-ylang, vanilla, and clove production.' },
  { iso: '178', code: 'CG', name: 'Republic of the Congo', capital: 'Brazzaville', continent: 'Africa', subregion: 'Central Africa', lat: -0.23, lon: 15.83, fact: 'Brazzaville and Kinshasa sit directly across the Congo River, the closest pair of capitals.' },
  { iso: '180', code: 'CD', name: 'DR Congo', capital: 'Kinshasa', continent: 'Africa', subregion: 'Central Africa', lat: -4.04, lon: 21.76, fact: 'Contains the second-largest tropical rainforest in the world after the Amazon.' },
  { iso: '384', code: 'CI', name: "Cote d'Ivoire", capital: 'Yamoussoukro', continent: 'Africa', subregion: 'West Africa', lat: 7.54, lon: -5.55, fact: 'The world\'s leading producer and exporter of cocoa beans.' },
  { iso: '262', code: 'DJ', name: 'Djibouti', capital: 'Djibouti', continent: 'Africa', subregion: 'East Africa', lat: 11.83, lon: 42.59, fact: 'Lake Assal in Djibouti is the lowest land point in Africa at 155 meters below sea level.' },
  { iso: '818', code: 'EG', name: 'Egypt', capital: 'Cairo', continent: 'Africa', subregion: 'North Africa', lat: 26.82, lon: 30.80, fact: 'Straddles Africa and Asia via the Sinai Peninsula and the Suez Canal.' },
  { iso: '226', code: 'GQ', name: 'Equatorial Guinea', capital: 'Malabo', continent: 'Africa', subregion: 'Central Africa', lat: 1.65, lon: 10.27, fact: 'The only sovereign African state where Spanish is an official language.' },
  { iso: '232', code: 'ER', name: 'Eritrea', capital: 'Asmara', continent: 'Africa', subregion: 'East Africa', lat: 15.18, lon: 39.78, fact: 'Asmara is renowned for its preserved early 20th-century modernist architecture.' },
  { iso: '748', code: 'SZ', name: 'Eswatini', capital: 'Mbabane', continent: 'Africa', subregion: 'Southern Africa', lat: -26.52, lon: 31.47, fact: 'One of Africa\'s smallest countries, formerly known as Swaziland.' },
  { iso: '231', code: 'ET', name: 'Ethiopia', capital: 'Addis Ababa', continent: 'Africa', subregion: 'East Africa', lat: 9.15, lon: 40.49, fact: 'Uses a traditional calendar with 13 months and is the birthplace of Arabica coffee.' },
  { iso: '266', code: 'GA', name: 'Gabon', capital: 'Libreville', continent: 'Africa', subregion: 'Central Africa', lat: -0.80, lon: 11.61, fact: 'Nearly 88% of Gabon is covered by tropical rainforest.' },
  { iso: '270', code: 'GM', name: 'Gambia', capital: 'Banjul', continent: 'Africa', subregion: 'West Africa', lat: 13.44, lon: -15.31, fact: 'The smallest country on mainland Africa, following the winding Gambia River.' },
  { iso: '288', code: 'GH', name: 'Ghana', capital: 'Accra', continent: 'Africa', subregion: 'West Africa', lat: 7.95, lon: -1.02, fact: 'Contains Lake Volta, one of the largest human-made reservoirs by surface area.' },
  { iso: '324', code: 'GN', name: 'Guinea', capital: 'Conakry', continent: 'Africa', subregion: 'West Africa', lat: 9.95, lon: -9.70, fact: 'The Fouta Djallon highlands in Guinea are the source of the Niger and Senegal rivers.' },
  { iso: '624', code: 'GW', name: 'Guinea-Bissau', capital: 'Bissau', continent: 'Africa', subregion: 'West Africa', lat: 11.80, lon: -15.18, fact: 'Includes the Bijagos Archipelago of 88 islands, home to rare saltwater hippos.' },
  { iso: '404', code: 'KE', name: 'Kenya', capital: 'Nairobi', continent: 'Africa', subregion: 'East Africa', lat: -0.02, lon: 37.91, fact: 'Nairobi is the only capital city in the world with a major wildlife national park inside its borders.' },
  { iso: '426', code: 'LS', name: 'Lesotho', capital: 'Maseru', continent: 'Africa', subregion: 'Southern Africa', lat: -29.61, lon: 28.23, fact: 'The only independent country in the world whose entire territory lies above 1,000 meters.' },
  { iso: '430', code: 'LR', name: 'Liberia', capital: 'Monrovia', continent: 'Africa', subregion: 'West Africa', lat: 6.43, lon: -9.43, fact: 'Monrovia is named after U.S. President James Monroe.' },
  { iso: '434', code: 'LY', name: 'Libya', capital: 'Tripoli', continent: 'Africa', subregion: 'North Africa', lat: 26.34, lon: 17.23, fact: 'Over 90% of Libya lies within the Sahara Desert.' },
  { iso: '450', code: 'MG', name: 'Madagascar', capital: 'Antananarivo', continent: 'Africa', subregion: 'East Africa', lat: -18.77, lon: 46.87, fact: 'Roughly 90% of Madagascar\'s wildlife, including all wild lemurs, exists nowhere else.' },
  { iso: '454', code: 'MW', name: 'Malawi', capital: 'Lilongwe', continent: 'Africa', subregion: 'East Africa', lat: -13.25, lon: 34.30, fact: 'Lake Malawi contains more species of fish than any other lake on Earth.' },
  { iso: '466', code: 'ML', name: 'Mali', capital: 'Bamako', continent: 'Africa', subregion: 'West Africa', lat: 17.57, lon: -4.00, fact: 'Home to the historic Saharan scholarship city of Timbuktu.' },
  { iso: '478', code: 'MR', name: 'Mauritania', capital: 'Nouakchott', continent: 'Africa', subregion: 'West Africa', lat: 21.01, lon: -10.94, fact: 'Features the Richat Structure, a 40-km-wide concentric rock formation visible from space.' },
  { iso: '480', code: 'MU', name: 'Mauritius', capital: 'Port Louis', continent: 'Africa', subregion: 'East Africa', lat: -20.35, lon: 57.55, fact: 'An Indian Ocean volcanic island famous as the historic home of the extinct dodo.' },
  { iso: '504', code: 'MA', name: 'Morocco', capital: 'Rabat', continent: 'Africa', subregion: 'North Africa', lat: 31.79, lon: -7.09, fact: 'Home to the University of al-Qarawiyyin in Fez, founded in 859 CE.' },
  { iso: '508', code: 'MZ', name: 'Mozambique', capital: 'Maputo', continent: 'Africa', subregion: 'East Africa', lat: -18.67, lon: 35.53, fact: 'Boasts over 2,400 km of Indian Ocean coastline and the Bazaruto Archipelago.' },
  { iso: '516', code: 'NA', name: 'Namibia', capital: 'Windhoek', continent: 'Africa', subregion: 'Southern Africa', lat: -22.96, lon: 18.49, fact: 'Contains the Namib Desert, widely considered the oldest desert in the world.' },
  { iso: '562', code: 'NE', name: 'Niger', capital: 'Niamey', continent: 'Africa', subregion: 'West Africa', lat: 17.61, lon: 8.08, fact: 'Named after the Niger River, West Africa\'s principal waterway.' },
  { iso: '566', code: 'NG', name: 'Nigeria', capital: 'Abuja', continent: 'Africa', subregion: 'West Africa', lat: 9.08, lon: 8.68, fact: 'Africa\'s most populous country, with more than 500 spoken languages.' },
  { iso: '646', code: 'RW', name: 'Rwanda', capital: 'Kigali', continent: 'Africa', subregion: 'East Africa', lat: -1.94, lon: 29.87, fact: 'Known as the "Land of a Thousand Hills" for its lush mountainous terrain.' },
  { iso: '678', code: 'ST', name: 'Sao Tome and Principe', capital: 'Sao Tome', continent: 'Africa', subregion: 'Central Africa', lat: 0.19, lon: 6.61, fact: 'A two-island nation sitting almost directly on the Equator in the Gulf of Guinea.' },
  { iso: '686', code: 'SN', name: 'Senegal', capital: 'Dakar', continent: 'Africa', subregion: 'West Africa', lat: 14.50, lon: -14.45, fact: 'Cap-Vert near Dakar is the westernmost point of continental Africa.' },
  { iso: '690', code: 'SC', name: 'Seychelles', capital: 'Victoria', continent: 'Africa', subregion: 'East Africa', lat: -4.68, lon: 55.49, fact: 'An archipelago of 115 granite and coral islands northeast of Madagascar.' },
  { iso: '694', code: 'SL', name: 'Sierra Leone', capital: 'Freetown', continent: 'Africa', subregion: 'West Africa', lat: 8.46, lon: -11.78, fact: 'Freetown possesses one of the largest natural harbors in the world.' },
  { iso: '706', code: 'SO', name: 'Somalia', capital: 'Mogadishu', continent: 'Africa', subregion: 'East Africa', lat: 5.15, lon: 46.20, fact: 'Has the longest coastline on mainland Africa, stretching over 3,000 km.' },
  { iso: '710', code: 'ZA', name: 'South Africa', capital: 'Pretoria', continent: 'Africa', subregion: 'Southern Africa', lat: -30.56, lon: 22.94, fact: 'Has three capitals: Pretoria (executive), Cape Town (legislative), and Bloemfontein (judicial).' },
  { iso: '728', code: 'SS', name: 'South Sudan', capital: 'Juba', continent: 'Africa', subregion: 'East Africa', lat: 6.88, lon: 31.31, fact: 'Became the world\'s newest sovereign nation when it gained independence in 2011.' },
  { iso: '729', code: 'SD', name: 'Sudan', capital: 'Khartoum', continent: 'Africa', subregion: 'North Africa', lat: 12.86, lon: 30.22, fact: 'Khartoum sits where the Blue Nile and White Nile rivers meet.' },
  { iso: '834', code: 'TZ', name: 'Tanzania', capital: 'Dodoma', continent: 'Africa', subregion: 'East Africa', lat: -6.37, lon: 34.89, fact: 'Home to Mount Kilimanjaro, Africa\'s highest peak, and the Serengeti plains.' },
  { iso: '768', code: 'TG', name: 'Togo', capital: 'Lome', continent: 'Africa', subregion: 'West Africa', lat: 8.62, lon: 0.82, fact: 'A narrow West African country stretching 560 km inland from a short coast.' },
  { iso: '788', code: 'TN', name: 'Tunisia', capital: 'Tunis', continent: 'Africa', subregion: 'North Africa', lat: 33.89, lon: 9.54, fact: 'Contains Cape Angela, the northernmost point on the African continent.' },
  { iso: '800', code: 'UG', name: 'Uganda', capital: 'Kampala', continent: 'Africa', subregion: 'East Africa', lat: 1.37, lon: 32.29, fact: 'Straddles the Equator and borders Lake Victoria, Africa\'s largest lake.' },
  { iso: '894', code: 'ZM', name: 'Zambia', capital: 'Lusaka', continent: 'Africa', subregion: 'Southern Africa', lat: -13.13, lon: 27.85, fact: 'Shares Victoria Falls (Mosi-oa-Tunya) with neighboring Zimbabwe.' },
  { iso: '716', code: 'ZW', name: 'Zimbabwe', capital: 'Harare', continent: 'Africa', subregion: 'Southern Africa', lat: -19.02, lon: 29.15, fact: 'Named after Great Zimbabwe, the monumental stone city built centuries ago.' },

  // ======================== ASIA (48) ========================
  { iso: '004', code: 'AF', name: 'Afghanistan', capital: 'Kabul', continent: 'Asia', subregion: 'South Asia', lat: 33.94, lon: 67.71, fact: 'Crossed by the towering Hindu Kush mountain range.' },
  { iso: '051', code: 'AM', name: 'Armenia', capital: 'Yerevan', continent: 'Asia', subregion: 'West Asia', lat: 40.07, lon: 45.04, fact: 'Yerevan is one of the oldest continuously inhabited cities in the world.' },
  { iso: '031', code: 'AZ', name: 'Azerbaijan', capital: 'Baku', continent: 'Asia', subregion: 'West Asia', lat: 40.14, lon: 47.58, fact: 'Baku is the lowest-lying national capital in the world at 28 meters below sea level.' },
  { iso: '048', code: 'BH', name: 'Bahrain', capital: 'Manama', continent: 'Asia', subregion: 'West Asia', lat: 26.07, lon: 50.56, fact: 'An island kingdom connected to Saudi Arabia by the 25-km King Fahd Causeway.' },
  { iso: '050', code: 'BD', name: 'Bangladesh', capital: 'Dhaka', continent: 'Asia', subregion: 'South Asia', lat: 23.68, lon: 90.36, fact: 'Sits on the vast Ganges-Brahmaputra Delta and holds the largest mangrove forest, the Sundarbans.' },
  { iso: '064', code: 'BT', name: 'Bhutan', capital: 'Thimphu', continent: 'Asia', subregion: 'South Asia', lat: 27.51, lon: 90.43, fact: 'Measures progress through Gross National Happiness and is carbon-negative.' },
  { iso: '096', code: 'BN', name: 'Brunei', capital: 'Bandar Seri Begawan', continent: 'Asia', subregion: 'Southeast Asia', lat: 4.54, lon: 114.73, fact: 'Located on the northern coast of Borneo and known for its historic water village Kampong Ayer.' },
  { iso: '116', code: 'KH', name: 'Cambodia', capital: 'Phnom Penh', continent: 'Asia', subregion: 'Southeast Asia', lat: 12.57, lon: 104.99, fact: 'Its flag features Angkor Wat, the largest religious monument in the world.' },
  { iso: '156', code: 'CN', name: 'China', capital: 'Beijing', continent: 'Asia', subregion: 'East Asia', lat: 35.86, lon: 104.20, fact: 'Despite spanning five geographical time zones, the entire country observes one standard time.' },
  { iso: '196', code: 'CY', name: 'Cyprus', capital: 'Nicosia', continent: 'Asia', subregion: 'West Asia', lat: 35.13, lon: 33.43, fact: 'The third-largest island in the Mediterranean Sea.' },
  { iso: '268', code: 'GE', name: 'Georgia', capital: 'Tbilisi', continent: 'Asia', subregion: 'West Asia', lat: 42.32, lon: 43.36, fact: 'Sitting in the Caucasus Mountains, it has one of the oldest winemaking traditions on Earth.' },
  { iso: '356', code: 'IN', name: 'India', capital: 'New Delhi', continent: 'Asia', subregion: 'South Asia', lat: 20.59, lon: 78.96, fact: 'The world\'s most populous country, stretching from the Himalayas to the Indian Ocean.' },
  { iso: '360', code: 'ID', name: 'Indonesia', capital: 'Jakarta', continent: 'Asia', subregion: 'Southeast Asia', lat: -0.79, lon: 113.92, fact: 'The largest archipelagic state in the world, spanning more than 17,000 islands.' },
  { iso: '364', code: 'IR', name: 'Iran', capital: 'Tehran', continent: 'Asia', subregion: 'West Asia', lat: 32.43, lon: 53.69, fact: 'Home to the Lut Desert and the ancient Persian city of Persepolis.' },
  { iso: '368', code: 'IQ', name: 'Iraq', capital: 'Baghdad', continent: 'Asia', subregion: 'West Asia', lat: 33.22, lon: 43.68, fact: 'Ancient Mesopotamia between the Tigris and Euphrates rivers flourished here.' },
  { iso: '376', code: 'IL', name: 'Israel', capital: 'Jerusalem', continent: 'Asia', subregion: 'West Asia', lat: 31.05, lon: 34.85, fact: 'Borders the Dead Sea, the lowest land elevation on the surface of the Earth.' },
  { iso: '392', code: 'JP', name: 'Japan', capital: 'Tokyo', continent: 'Asia', subregion: 'East Asia', lat: 36.20, lon: 138.25, fact: 'An East Asian archipelago spanning nearly 14,000 islands along the Pacific Ring of Fire.' },
  { iso: '400', code: 'JO', name: 'Jordan', capital: 'Amman', continent: 'Asia', subregion: 'West Asia', lat: 30.59, lon: 36.24, fact: 'Home to the rose-red rock-carved city of Petra.' },
  { iso: '398', code: 'KZ', name: 'Kazakhstan', capital: 'Astana', continent: 'Asia', subregion: 'Central Asia', lat: 48.02, lon: 66.92, fact: 'The largest landlocked country in the world by a wide margin.' },
  { iso: '414', code: 'KW', name: 'Kuwait', capital: 'Kuwait City', continent: 'Asia', subregion: 'West Asia', lat: 29.31, lon: 47.48, fact: 'Located at the northwestern tip of the Persian Gulf.' },
  { iso: '417', code: 'KG', name: 'Kyrgyzstan', capital: 'Bishkek', continent: 'Asia', subregion: 'Central Asia', lat: 41.20, lon: 74.77, fact: 'Over 90% of the country sits at elevations higher than 1,500 meters in the Tian Shan.' },
  { iso: '418', code: 'LA', name: 'Laos', capital: 'Vientiane', continent: 'Asia', subregion: 'Southeast Asia', lat: 19.86, lon: 102.50, fact: 'The only landlocked country in Southeast Asia, traced by the Mekong River.' },
  { iso: '422', code: 'LB', name: 'Lebanon', capital: 'Beirut', continent: 'Asia', subregion: 'West Asia', lat: 33.85, lon: 35.86, fact: 'Famous for its ancient mountain cedar groves, featured at the center of its flag.' },
  { iso: '458', code: 'MY', name: 'Malaysia', capital: 'Kuala Lumpur', continent: 'Asia', subregion: 'Southeast Asia', lat: 4.21, lon: 101.98, fact: 'Split between Peninsular Malaysia and East Malaysia on the island of Borneo.' },
  { iso: '462', code: 'MV', name: 'Maldives', capital: 'Male', continent: 'Asia', subregion: 'South Asia', lat: 3.20, lon: 73.22, fact: 'The lowest-lying country on Earth, averaging just 1.5 meters above sea level.' },
  { iso: '496', code: 'MN', name: 'Mongolia', capital: 'Ulaanbaatar', continent: 'Asia', subregion: 'East Asia', lat: 46.86, lon: 103.85, fact: 'The most sparsely populated sovereign country in the world.' },
  { iso: '104', code: 'MM', name: 'Myanmar', capital: 'Naypyidaw', continent: 'Asia', subregion: 'Southeast Asia', lat: 21.92, lon: 95.96, fact: 'Home to the ancient temple plain of Bagan along the Irrawaddy River.' },
  { iso: '524', code: 'NP', name: 'Nepal', capital: 'Kathmandu', continent: 'Asia', subregion: 'South Asia', lat: 28.39, lon: 84.12, fact: 'Has the only non-rectangular national flag and contains eight of the ten tallest peaks.' },
  { iso: '408', code: 'KP', name: 'North Korea', capital: 'Pyongyang', continent: 'Asia', subregion: 'East Asia', lat: 40.34, lon: 127.51, fact: 'Occupies the northern half of the mountainous Korean Peninsula.' },
  { iso: '512', code: 'OM', name: 'Oman', capital: 'Muscat', continent: 'Asia', subregion: 'West Asia', lat: 21.47, lon: 55.98, fact: 'Includes the Musandam exclave overlooking the strategic Strait of Hormuz.' },
  { iso: '586', code: 'PK', name: 'Pakistan', capital: 'Islamabad', continent: 'Asia', subregion: 'South Asia', lat: 30.38, lon: 69.35, fact: 'Home to K2, the second-highest mountain on Earth, in the Karakoram range.' },
  { iso: '275', code: 'PS', name: 'Palestine', capital: 'Ramallah', continent: 'Asia', subregion: 'West Asia', lat: 31.95, lon: 35.23, fact: 'Jericho in the West Bank is one of the oldest continuously inhabited cities on Earth.' },
  { iso: '608', code: 'PH', name: 'Philippines', capital: 'Manila', continent: 'Asia', subregion: 'Southeast Asia', lat: 12.88, lon: 121.77, fact: 'An archipelago of more than 7,600 islands in the western Pacific Ocean.' },
  { iso: '634', code: 'QA', name: 'Qatar', capital: 'Doha', continent: 'Asia', subregion: 'West Asia', lat: 25.35, lon: 51.18, fact: 'A desert peninsula jutting northward into the Persian Gulf.' },
  { iso: '682', code: 'SA', name: 'Saudi Arabia', capital: 'Riyadh', continent: 'Asia', subregion: 'West Asia', lat: 23.89, lon: 45.08, fact: 'Contains the Rub\' al Khali (Empty Quarter), the largest contiguous sand desert.' },
  { iso: '702', code: 'SG', name: 'Singapore', capital: 'Singapore', continent: 'Asia', subregion: 'Southeast Asia', lat: 1.35, lon: 103.82, fact: 'One of only three surviving city-states in the world, lying just north of the Equator.' },
  { iso: '410', code: 'KR', name: 'South Korea', capital: 'Seoul', continent: 'Asia', subregion: 'East Asia', lat: 35.91, lon: 127.77, fact: 'Seoul\'s surrounding mountains and Jeju\'s volcanic lava tubes are celebrated landmarks.' },
  { iso: '144', code: 'LK', name: 'Sri Lanka', capital: 'Sri Jayawardenepura Kotte', continent: 'Asia', subregion: 'South Asia', lat: 7.87, lon: 80.77, fact: 'An island nation off southern India known historically as Ceylon.' },
  { iso: '760', code: 'SY', name: 'Syria', capital: 'Damascus', continent: 'Asia', subregion: 'West Asia', lat: 34.80, lon: 38.99, fact: 'Damascus has been continuously inhabited for thousands of years.' },
  { iso: '762', code: 'TJ', name: 'Tajikistan', capital: 'Dushanbe', continent: 'Asia', subregion: 'Central Asia', lat: 38.86, lon: 71.28, fact: 'More than 90% of Tajikistan is covered by the Pamir and Alay mountain ranges.' },
  { iso: '764', code: 'TH', name: 'Thailand', capital: 'Bangkok', continent: 'Asia', subregion: 'Southeast Asia', lat: 15.87, lon: 100.99, fact: 'The only Southeast Asian country never colonized by a European power.' },
  { iso: '626', code: 'TL', name: 'Timor-Leste', capital: 'Dili', continent: 'Asia', subregion: 'Southeast Asia', lat: -8.87, lon: 125.73, fact: 'The first new sovereign state of the 21st century, gaining independence in 2002.' },
  { iso: '792', code: 'TR', name: 'Turkey', capital: 'Ankara', continent: 'Asia', subregion: 'West Asia', lat: 38.96, lon: 35.24, fact: 'Istanbul is the world\'s only major city spanning both Europe and Asia.' },
  { iso: '795', code: 'TM', name: 'Turkmenistan', capital: 'Ashgabat', continent: 'Asia', subregion: 'Central Asia', lat: 38.97, lon: 59.56, fact: 'Over 80% of its territory is covered by the Karakum Desert.' },
  { iso: '784', code: 'AE', name: 'United Arab Emirates', capital: 'Abu Dhabi', continent: 'Asia', subregion: 'West Asia', lat: 23.42, lon: 53.85, fact: 'A federation of seven emirates along the southeastern coast of the Arabian Peninsula.' },
  { iso: '860', code: 'UZ', name: 'Uzbekistan', capital: 'Tashkent', continent: 'Asia', subregion: 'Central Asia', lat: 41.38, lon: 64.59, fact: 'One of only two doubly landlocked countries on Earth (along with Liechtenstein).' },
  { iso: '704', code: 'VN', name: 'Vietnam', capital: 'Hanoi', continent: 'Asia', subregion: 'Southeast Asia', lat: 14.06, lon: 108.28, fact: 'Contains Son Doong, the largest known cave passage on Earth by volume.' },
  { iso: '887', code: 'YE', name: 'Yemen', capital: "Sana'a", continent: 'Asia', subregion: 'West Asia', lat: 15.55, lon: 48.52, fact: 'Includes Socotra Island, famous for its umbrella-shaped Dragon\'s Blood trees.' },

  // ======================== EUROPE (44) ========================
  { iso: '008', code: 'AL', name: 'Albania', capital: 'Tirana', continent: 'Europe', subregion: 'Southern Europe', lat: 41.15, lon: 20.17, fact: 'Called Shqiperia locally, meaning "Land of the Eagles".' },
  { iso: '020', code: 'AD', name: 'Andorra', capital: 'Andorra la Vella', continent: 'Europe', subregion: 'Southern Europe', lat: 42.55, lon: 1.60, fact: 'Nestled high in the Pyrenees between France and Spain, it has Europe\'s highest capital.' },
  { iso: '040', code: 'AT', name: 'Austria', capital: 'Vienna', continent: 'Europe', subregion: 'Central Europe', lat: 47.52, lon: 14.55, fact: 'The Alps cover roughly 62% of Austria\'s territory.' },
  { iso: '112', code: 'BY', name: 'Belarus', capital: 'Minsk', continent: 'Europe', subregion: 'Eastern Europe', lat: 53.71, lon: 27.95, fact: 'Known for its vast Bialowieza primeval forest, home to European bison.' },
  { iso: '056', code: 'BE', name: 'Belgium', capital: 'Brussels', continent: 'Europe', subregion: 'Western Europe', lat: 50.50, lon: 4.47, fact: 'Brussels serves as the primary administrative seat of the European Union.' },
  { iso: '070', code: 'BA', name: 'Bosnia and Herzegovina', capital: 'Sarajevo', continent: 'Europe', subregion: 'Southern Europe', lat: 43.92, lon: 17.68, fact: 'Has just 20 km of Adriatic coastline around the town of Neum.' },
  { iso: '100', code: 'BG', name: 'Bulgaria', capital: 'Sofia', continent: 'Europe', subregion: 'Eastern Europe', lat: 42.73, lon: 25.49, fact: 'The Cyrillic alphabet was developed in the First Bulgarian Empire in the 9th century.' },
  { iso: '191', code: 'HR', name: 'Croatia', capital: 'Zagreb', continent: 'Europe', subregion: 'Southern Europe', lat: 45.10, lon: 15.20, fact: 'Its Dalmatian coast features more than 1,200 islands and islets.' },
  { iso: '203', code: 'CZ', name: 'Czechia', capital: 'Prague', continent: 'Europe', subregion: 'Central Europe', lat: 49.82, lon: 15.47, fact: 'Bohemia and Moravia give Czechia one of the highest castle densities in Europe.' },
  { iso: '208', code: 'DK', name: 'Denmark', capital: 'Copenhagen', continent: 'Europe', subregion: 'Northern Europe', lat: 56.26, lon: 9.50, fact: 'Consists of the Jutland Peninsula and over 400 islands in the Baltic and North Seas.' },
  { iso: '233', code: 'EE', name: 'Estonia', capital: 'Tallinn', continent: 'Europe', subregion: 'Northern Europe', lat: 58.60, lon: 25.01, fact: 'Over half of Estonia is forested and it includes more than 2,000 islands.' },
  { iso: '246', code: 'FI', name: 'Finland', capital: 'Helsinki', continent: 'Europe', subregion: 'Northern Europe', lat: 61.92, lon: 25.75, fact: 'Called the "Land of a Thousand Lakes"—it actually has roughly 188,000 lakes.' },
  { iso: '250', code: 'FR', name: 'France', capital: 'Paris', continent: 'Europe', subregion: 'Western Europe', lat: 46.23, lon: 2.21, fact: 'Because of its overseas territories, France spans 12 time zones, more than any other country.' },
  { iso: '276', code: 'DE', name: 'Germany', capital: 'Berlin', continent: 'Europe', subregion: 'Central Europe', lat: 51.17, lon: 10.45, fact: 'Shares land borders with nine neighboring countries, more than any other European nation.' },
  { iso: '300', code: 'GR', name: 'Greece', capital: 'Athens', continent: 'Europe', subregion: 'Southern Europe', lat: 39.07, lon: 21.82, fact: 'Boasts the longest coastline in the Mediterranean Basin across thousands of islands.' },
  { iso: '348', code: 'HU', name: 'Hungary', capital: 'Budapest', continent: 'Europe', subregion: 'Central Europe', lat: 47.16, lon: 19.50, fact: 'Budapest sits atop more than 100 natural thermal hot springs.' },
  { iso: '352', code: 'IS', name: 'Iceland', capital: 'Reykjavik', continent: 'Europe', subregion: 'Northern Europe', lat: 64.96, lon: -19.02, fact: 'Reykjavik is the world\'s northernmost capital of a sovereign state.' },
  { iso: '372', code: 'IE', name: 'Ireland', capital: 'Dublin', continent: 'Europe', subregion: 'Northern Europe', lat: 53.41, lon: -8.24, fact: 'Known as the Emerald Isle for its mild Atlantic climate and green pastures.' },
  { iso: '380', code: 'IT', name: 'Italy', capital: 'Rome', continent: 'Europe', subregion: 'Southern Europe', lat: 41.87, lon: 12.57, fact: 'Completely surrounds two independent microstates: San Marino and Vatican City.' },
  { iso: '428', code: 'LV', name: 'Latvia', capital: 'Riga', continent: 'Europe', subregion: 'Northern Europe', lat: 56.88, lon: 24.60, fact: 'Riga is celebrated for having the largest concentration of Art Nouveau buildings in Europe.' },
  { iso: '438', code: 'LI', name: 'Liechtenstein', capital: 'Vaduz', continent: 'Europe', subregion: 'Central Europe', lat: 47.17, lon: 9.56, fact: 'Squeezed between Switzerland and Austria, it is one of two doubly landlocked nations.' },
  { iso: '440', code: 'LT', name: 'Lithuania', capital: 'Vilnius', continent: 'Europe', subregion: 'Northern Europe', lat: 55.17, lon: 23.88, fact: 'Features the Curonian Spit, a 98-km curved sand dune peninsula along the Baltic Sea.' },
  { iso: '442', code: 'LU', name: 'Luxembourg', capital: 'Luxembourg', continent: 'Europe', subregion: 'Western Europe', lat: 49.82, lon: 6.13, fact: 'Became the first country in the world to make all public transit free nationwide.' },
  { iso: '470', code: 'MT', name: 'Malta', capital: 'Valletta', continent: 'Europe', subregion: 'Southern Europe', lat: 35.94, lon: 14.38, fact: 'Valletta is the smallest national capital in the European Union by area.' },
  { iso: '498', code: 'MD', name: 'Moldova', capital: 'Chisinau', continent: 'Europe', subregion: 'Eastern Europe', lat: 47.41, lon: 28.37, fact: 'Home to Milestii Mici, which holds the world\'s largest underground wine cellar.' },
  { iso: '492', code: 'MC', name: 'Monaco', capital: 'Monaco', continent: 'Europe', subregion: 'Western Europe', lat: 43.74, lon: 7.42, fact: 'The second-smallest country on Earth and the most densely populated.' },
  { iso: '499', code: 'ME', name: 'Montenegro', capital: 'Podgorica', continent: 'Europe', subregion: 'Southern Europe', lat: 42.71, lon: 19.37, fact: 'Contains the Tara River Canyon, the deepest river gorge in Europe.' },
  { iso: '528', code: 'NL', name: 'Netherlands', capital: 'Amsterdam', continent: 'Europe', subregion: 'Western Europe', lat: 52.13, lon: 5.29, fact: 'Roughly one-quarter of the country lies below sea level, protected by dikes and polders.' },
  { iso: '807', code: 'MK', name: 'North Macedonia', capital: 'Skopje', continent: 'Europe', subregion: 'Southern Europe', lat: 41.61, lon: 21.75, fact: 'Shares Lake Ohrid, one of Europe\'s oldest and deepest lakes.' },
  { iso: '578', code: 'NO', name: 'Norway', capital: 'Oslo', continent: 'Europe', subregion: 'Northern Europe', lat: 60.47, lon: 8.47, fact: 'Its deeply indented coast of fjords and islands creates over 25,000 km of coastline.' },
  { iso: '616', code: 'PL', name: 'Poland', capital: 'Warsaw', continent: 'Europe', subregion: 'Central Europe', lat: 51.92, lon: 19.15, fact: 'Home to the Wieliczka Salt Mine, operating continuously since the 13th century.' },
  { iso: '620', code: 'PT', name: 'Portugal', capital: 'Lisbon', continent: 'Europe', subregion: 'Southern Europe', lat: 39.40, lon: -8.22, fact: 'Cabo da Roca near Lisbon is the westernmost point of continental Europe.' },
  { iso: '642', code: 'RO', name: 'Romania', capital: 'Bucharest', continent: 'Europe', subregion: 'Eastern Europe', lat: 45.94, lon: 24.97, fact: 'Contains the Danube Delta, Europe\'s best-preserved river delta wetland.' },
  { iso: '643', code: 'RU', name: 'Russia', capital: 'Moscow', continent: 'Europe', subregion: 'Eastern Europe', lat: 61.52, lon: 105.32, fact: 'The largest country on Earth by land area, stretching across 11 time zones.' },
  { iso: '674', code: 'SM', name: 'San Marino', capital: 'San Marino', continent: 'Europe', subregion: 'Southern Europe', lat: 43.94, lon: 12.46, fact: 'Founded in 301 CE atop Mount Titano, making it the world\'s oldest surviving republic.' },
  { iso: '688', code: 'RS', name: 'Serbia', capital: 'Belgrade', continent: 'Europe', subregion: 'Southern Europe', lat: 44.02, lon: 21.01, fact: 'Belgrade sits at the dramatic confluence of the Danube and Sava rivers.' },
  { iso: '703', code: 'SK', name: 'Slovakia', capital: 'Bratislava', continent: 'Europe', subregion: 'Central Europe', lat: 48.67, lon: 19.70, fact: 'Bratislava is the only national capital bordering two other countries (Austria and Hungary).' },
  { iso: '705', code: 'SI', name: 'Slovenia', capital: 'Ljubljana', continent: 'Europe', subregion: 'Southern Europe', lat: 46.15, lon: 14.99, fact: 'Home to Postojna Cave and the Julian Alps around glacial Lake Bled.' },
  { iso: '724', code: 'ES', name: 'Spain', capital: 'Madrid', continent: 'Europe', subregion: 'Southern Europe', lat: 40.46, lon: -3.75, fact: 'Madrid is the highest-elevation major capital city in Europe at 650 meters.' },
  { iso: '752', code: 'SE', name: 'Sweden', capital: 'Stockholm', continent: 'Europe', subregion: 'Northern Europe', lat: 60.13, lon: 18.64, fact: 'Stockholm is built across 14 islands connected by more than 50 bridges.' },
  { iso: '756', code: 'CH', name: 'Switzerland', capital: 'Bern', continent: 'Europe', subregion: 'Central Europe', lat: 46.82, lon: 8.23, fact: 'Its flag is one of only two square national flags in the world (with Vatican City).' },
  { iso: '804', code: 'UA', name: 'Ukraine', capital: 'Kyiv', continent: 'Europe', subregion: 'Eastern Europe', lat: 48.38, lon: 31.17, fact: 'The largest country located entirely within Europe.' },
  { iso: '826', code: 'GB', name: 'United Kingdom', capital: 'London', continent: 'Europe', subregion: 'Northern Europe', lat: 55.38, lon: -3.44, fact: 'The Prime Meridian (0 degrees longitude) passes through Greenwich in London.' },
  { iso: '336', code: 'VA', name: 'Vatican City', capital: 'Vatican City', continent: 'Europe', subregion: 'Southern Europe', lat: 41.90, lon: 12.45, fact: 'The smallest internationally recognized independent state in the world at 0.49 sq km.' },

  // ======================== NORTH AMERICA (23) ========================
  { iso: '028', code: 'AG', name: 'Antigua and Barbuda', capital: "St. John's", continent: 'North America', subregion: 'Caribbean', lat: 17.06, lon: -61.80, fact: 'Celebrated in the Eastern Caribbean as the island of 365 beaches.' },
  { iso: '044', code: 'BS', name: 'Bahamas', capital: 'Nassau', continent: 'North America', subregion: 'Caribbean', lat: 25.03, lon: -77.40, fact: 'A coral archipelago of roughly 700 islands and cays across shallow turquoise banks.' },
  { iso: '052', code: 'BB', name: 'Barbados', capital: 'Bridgetown', continent: 'North America', subregion: 'Caribbean', lat: 13.19, lon: -59.54, fact: 'The easternmost island in the Caribbean, formed primarily from uplifted coral.' },
  { iso: '084', code: 'BZ', name: 'Belize', capital: 'Belmopan', continent: 'North America', subregion: 'Central America', lat: 17.19, lon: -88.50, fact: 'Home to the Great Blue Hole and the second-longest barrier reef in the world.' },
  { iso: '124', code: 'CA', name: 'Canada', capital: 'Ottawa', continent: 'North America', subregion: 'Northern America', lat: 56.13, lon: -106.35, fact: 'Has the longest coastline of any country on Earth and more lakes than the rest combined.' },
  { iso: '188', code: 'CR', name: 'Costa Rica', capital: 'San Jose', continent: 'North America', subregion: 'Central America', lat: 9.75, lon: -83.75, fact: 'Generates nearly all its electricity from renewable hydro, geothermal, and wind power.' },
  { iso: '192', code: 'CU', name: 'Cuba', capital: 'Havana', continent: 'North America', subregion: 'Caribbean', lat: 21.52, lon: -77.78, fact: 'The largest island in the Caribbean Sea.' },
  { iso: '212', code: 'DM', name: 'Dominica', capital: 'Roseau', continent: 'North America', subregion: 'Caribbean', lat: 15.41, lon: -61.37, fact: 'Nicknamed the "Nature Island" for its boiling volcanic lake and lush rainforests.' },
  { iso: '214', code: 'DO', name: 'Dominican Republic', capital: 'Santo Domingo', continent: 'North America', subregion: 'Caribbean', lat: 18.74, lon: -70.16, fact: 'Shares the island of Hispaniola with Haiti and contains Pico Duarte, the Caribbean\'s highest peak.' },
  { iso: '222', code: 'SV', name: 'El Salvador', capital: 'San Salvador', continent: 'North America', subregion: 'Central America', lat: 13.79, lon: -88.90, fact: 'The smallest country in Central America and the only one without a Caribbean coast.' },
  { iso: '308', code: 'GD', name: 'Grenada', capital: "St. George's", continent: 'North America', subregion: 'Caribbean', lat: 12.12, lon: -61.68, fact: 'Known as the "Spice Isle" for its nutmeg, cinnamon, and cacao.' },
  { iso: '320', code: 'GT', name: 'Guatemala', capital: 'Guatemala City', continent: 'North America', subregion: 'Central America', lat: 15.78, lon: -90.23, fact: 'Contains Lake Atitlan, framed by three towering volcanic cones.' },
  { iso: '332', code: 'HT', name: 'Haiti', capital: 'Port-au-Prince', continent: 'North America', subregion: 'Caribbean', lat: 18.97, lon: -72.29, fact: 'Became the first independent nation in Latin America and the Caribbean in 1804.' },
  { iso: '340', code: 'HN', name: 'Honduras', capital: 'Tegucigalpa', continent: 'North America', subregion: 'Central America', lat: 15.20, lon: -86.24, fact: 'Contains the Rio Platano Biosphere Reserve and the ancient Maya site of Copan.' },
  { iso: '388', code: 'JM', name: 'Jamaica', capital: 'Kingston', continent: 'North America', subregion: 'Caribbean', lat: 18.11, lon: -77.30, fact: 'Named Xaymaca by the indigenous Taino, meaning "Land of Wood and Water".' },
  { iso: '484', code: 'MX', name: 'Mexico', capital: 'Mexico City', continent: 'North America', subregion: 'Central America', lat: 23.63, lon: -102.55, fact: 'Mexico City sits in a high volcanic valley at 2,240 meters above sea level.' },
  { iso: '558', code: 'NI', name: 'Nicaragua', capital: 'Managua', continent: 'North America', subregion: 'Central America', lat: 12.87, lon: -85.21, fact: 'Lake Nicaragua is large enough to host volcanic islands and freshwater bull sharks.' },
  { iso: '591', code: 'PA', name: 'Panama', capital: 'Panama City', continent: 'North America', subregion: 'Central America', lat: 8.54, lon: -80.78, fact: 'Thanks to its S-curve isthmus, the sun rises over the Pacific and sets over the Atlantic in spots.' },
  { iso: '659', code: 'KN', name: 'Saint Kitts and Nevis', capital: 'Basseterre', continent: 'North America', subregion: 'Caribbean', lat: 17.36, lon: -62.78, fact: 'The smallest sovereign state in the Western Hemisphere by both area and population.' },
  { iso: '662', code: 'LC', name: 'Saint Lucia', capital: 'Castries', continent: 'North America', subregion: 'Caribbean', lat: 13.91, lon: -60.98, fact: 'Famous for the twin volcanic Pitons rising straight out of the Caribbean Sea.' },
  { iso: '670', code: 'VC', name: 'Saint Vincent and the Grenadines', capital: 'Kingstown', continent: 'North America', subregion: 'Caribbean', lat: 12.98, lon: -61.29, fact: 'Comprises the volcanic island of Saint Vincent plus a chain of 32 Grenadine islands.' },
  { iso: '780', code: 'TT', name: 'Trinidad and Tobago', capital: 'Port of Spain', continent: 'North America', subregion: 'Caribbean', lat: 10.69, lon: -61.22, fact: 'Home to Pitch Lake, the largest natural deposit of asphalt in the world.' },
  { iso: '840', code: 'US', name: 'United States', capital: 'Washington, D.C.', continent: 'North America', subregion: 'Northern America', lat: 37.09, lon: -95.71, fact: 'Spans from Arctic Alaska to tropical Hawaii across 50 states.' },

  // ======================== SOUTH AMERICA (12) ========================
  { iso: '032', code: 'AR', name: 'Argentina', capital: 'Buenos Aires', continent: 'South America', subregion: 'South America', lat: -38.42, lon: -63.62, fact: 'Contains both the highest peak in the Americas (Aconcagua) and its lowest point.' },
  { iso: '068', code: 'BO', name: 'Bolivia', capital: 'Sucre', continent: 'South America', subregion: 'South America', lat: -16.29, lon: -63.59, fact: 'Home to Salar de Uyuni, the world\'s largest salt flat, plus La Paz as seat of government.' },
  { iso: '076', code: 'BR', name: 'Brazil', capital: 'Brasilia', continent: 'South America', subregion: 'South America', lat: -14.24, lon: -51.93, fact: 'Covers nearly half of South America and borders every country on the continent except Chile and Ecuador.' },
  { iso: '152', code: 'CL', name: 'Chile', capital: 'Santiago', continent: 'South America', subregion: 'South America', lat: -35.68, lon: -71.54, fact: 'Stretches over 4,300 km north-to-south from the Atacama Desert to Cape Horn.' },
  { iso: '170', code: 'CO', name: 'Colombia', capital: 'Bogota', continent: 'South America', subregion: 'South America', lat: 4.57, lon: -74.30, fact: 'The only South American country with coastlines on both the Pacific Ocean and Caribbean Sea.' },
  { iso: '218', code: 'EC', name: 'Ecuador', capital: 'Quito', continent: 'South America', subregion: 'South America', lat: -1.83, lon: -78.18, fact: 'Includes the Galapagos Islands, where volcanic biodiversity inspired Darwin.' },
  { iso: '328', code: 'GY', name: 'Guyana', capital: 'Georgetown', continent: 'South America', subregion: 'South America', lat: 4.86, lon: -58.93, fact: 'The only South American country where English is the official language.' },
  { iso: '600', code: 'PY', name: 'Paraguay', capital: 'Asuncion', continent: 'South America', subregion: 'South America', lat: -23.44, lon: -58.44, fact: 'Its flag is famous for displaying different emblems on its front and back sides.' },
  { iso: '604', code: 'PE', name: 'Peru', capital: 'Lima', continent: 'South America', subregion: 'South America', lat: -9.19, lon: -75.02, fact: 'Spans coastal deserts, the high Andes of Machu Picchu, and the headwaters of the Amazon.' },
  { iso: '740', code: 'SR', name: 'Suriname', capital: 'Paramaribo', continent: 'South America', subregion: 'South America', lat: 3.92, lon: -56.03, fact: 'The smallest sovereign state in South America, over 90% covered by rainforest.' },
  { iso: '858', code: 'UY', name: 'Uruguay', capital: 'Montevideo', continent: 'South America', subregion: 'South America', lat: -32.52, lon: -55.77, fact: 'Hosted and won the very first FIFA World Cup in Montevideo in 1930.' },
  { iso: '862', code: 'VE', name: 'Venezuela', capital: 'Caracas', continent: 'South America', subregion: 'South America', lat: 6.42, lon: -66.59, fact: 'Home to Angel Falls, the world\'s highest uninterrupted waterfall at 979 meters.' },

  // ======================== OCEANIA (14) ========================
  { iso: '036', code: 'AU', name: 'Australia', capital: 'Canberra', continent: 'Oceania', subregion: 'Australia and New Zealand', lat: -25.27, lon: 133.78, fact: 'The only nation that occupies an entire continent, ringed by the Great Barrier Reef.' },
  { iso: '242', code: 'FJ', name: 'Fiji', capital: 'Suva', continent: 'Oceania', subregion: 'Melanesia', lat: -17.71, lon: 178.07, fact: 'An archipelago of over 330 islands crossed by the 180th meridian.' },
  { iso: '296', code: 'KI', name: 'Kiribati', capital: 'Tarawa', continent: 'Oceania', subregion: 'Micronesia', lat: -3.37, lon: -168.73, fact: 'The only country in the world located in all four hemispheres (N, S, E, and W).' },
  { iso: '584', code: 'MH', name: 'Marshall Islands', capital: 'Majuro', continent: 'Oceania', subregion: 'Micronesia', lat: 7.13, lon: 171.18, fact: 'Comprises 29 coral atolls and five isolated islands in the central Pacific.' },
  { iso: '583', code: 'FM', name: 'Micronesia', capital: 'Palikir', continent: 'Oceania', subregion: 'Micronesia', lat: 7.43, lon: 150.55, fact: 'A federation of four island states spanning more than 600 Pacific islands.' },
  { iso: '520', code: 'NR', name: 'Nauru', capital: 'Yaren', continent: 'Oceania', subregion: 'Micronesia', lat: -0.52, lon: 166.93, fact: 'The smallest island nation on Earth at just 21 square kilometers.' },
  { iso: '554', code: 'NZ', name: 'New Zealand', capital: 'Wellington', continent: 'Oceania', subregion: 'Australia and New Zealand', lat: -40.90, lon: 174.89, fact: 'Wellington is the southernmost sovereign capital city in the world.' },
  { iso: '585', code: 'PW', name: 'Palau', capital: 'Ngerulmud', continent: 'Oceania', subregion: 'Micronesia', lat: 7.51, lon: 134.58, fact: 'Created the world\'s first nationwide shark sanctuary in its territorial waters.' },
  { iso: '598', code: 'PG', name: 'Papua New Guinea', capital: 'Port Moresby', continent: 'Oceania', subregion: 'Melanesia', lat: -6.31, lon: 143.96, fact: 'The most linguistically diverse country on Earth, with over 800 indigenous languages.' },
  { iso: '882', code: 'WS', name: 'Samoa', capital: 'Apia', continent: 'Oceania', subregion: 'Polynesia', lat: -13.76, lon: -172.10, fact: 'Consists mainly of two volcanic islands, Savai\'i and Upolu, in Polynesia.' },
  { iso: '090', code: 'SB', name: 'Solomon Islands', capital: 'Honiara', continent: 'Oceania', subregion: 'Melanesia', lat: -9.65, lon: 160.16, fact: 'An archipelago of nearly 1,000 islands east of Papua New Guinea.' },
  { iso: '776', code: 'TO', name: 'Tonga', capital: "Nuku'alofa", continent: 'Oceania', subregion: 'Polynesia', lat: -21.18, lon: -175.20, fact: 'The only Polynesian island nation never formally colonized by a foreign power.' },
  { iso: '798', code: 'TV', name: 'Tuvalu', capital: 'Funafuti', continent: 'Oceania', subregion: 'Polynesia', lat: -7.11, lon: 177.65, fact: 'A remote Polynesian nation of nine low-lying coral atolls halfway between Hawaii and Australia.' },
  { iso: '548', code: 'VU', name: 'Vanuatu', capital: 'Port Vila', continent: 'Oceania', subregion: 'Melanesia', lat: -15.38, lon: 166.96, fact: 'A Y-shaped volcanic archipelago of 83 islands in the South Pacific.' },
];

export const COUNTRY_BY_ISO: Record<string, Country> = Object.fromEntries(
  COUNTRIES.map((c) => [c.iso, c])
);

export const COUNTRY_BY_CODE: Record<string, Country> = Object.fromEntries(
  COUNTRIES.map((c) => [c.code, c])
);
