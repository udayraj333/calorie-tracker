package com.example.data.local

object IndianFoodSeedData {
  val defaultSavedFoods: List<SavedFoodEntity> = listOf(
    // Beverages
    SavedFoodEntity(name = "Coffee with Jaggery", category = "Beverages", servingDescription = "1 cup (200 ml)", calories = 92, proteinGrams = 3.2, carbsGrams = 14.5, fatsGrams = 2.4, notes = "Toned milk + 1.5 tsp jaggery"),
    SavedFoodEntity(name = "Coffee with Sugar", category = "Beverages", servingDescription = "1 cup (200 ml)", calories = 104, proteinGrams = 3.2, carbsGrams = 17.0, fatsGrams = 2.5, notes = "Toned milk + 2 tsp white sugar"),
    SavedFoodEntity(name = "Black Coffee (Unsweetened)", category = "Beverages", servingDescription = "1 cup (220 ml)", calories = 5, proteinGrams = 0.3, carbsGrams = 0.8, fatsGrams = 0.0),
    SavedFoodEntity(name = "Chai with Skimmed Milk", category = "Beverages", servingDescription = "1 cup (150 ml)", calories = 58, proteinGrams = 2.8, carbsGrams = 9.5, fatsGrams = 0.5, notes = "1 tsp sugar"),
    SavedFoodEntity(name = "Chai with Full-Cream Milk", category = "Beverages", servingDescription = "1 cup (150 ml)", calories = 112, proteinGrams = 3.4, carbsGrams = 11.8, fatsGrams = 5.6, notes = "1.5 tsp sugar"),
    SavedFoodEntity(name = "Masala Buttermilk (Chaas)", category = "Beverages", servingDescription = "1 glass (250 ml)", calories = 48, proteinGrams = 3.0, carbsGrams = 4.6, fatsGrams = 1.9),
    SavedFoodEntity(name = "Sweet Lassi", category = "Beverages", servingDescription = "1 glass (250 ml)", calories = 185, proteinGrams = 6.2, carbsGrams = 28.0, fatsGrams = 5.2),
    SavedFoodEntity(name = "Coconut Water", category = "Beverages", servingDescription = "1 glass (240 ml)", calories = 46, proteinGrams = 1.7, carbsGrams = 9.0, fatsGrams = 0.5),
    SavedFoodEntity(name = "Whey Protein Shake (Water)", category = "Beverages", servingDescription = "1 scoop (30g) in water", calories = 120, proteinGrams = 24.0, carbsGrams = 2.5, fatsGrams = 1.5),

    // Breads & Rotis
    SavedFoodEntity(name = "Phulka / Chapati (No Ghee)", category = "Breads", servingDescription = "1 medium (35g atta)", calories = 104, proteinGrams = 3.4, carbsGrams = 19.6, fatsGrams = 0.9),
    SavedFoodEntity(name = "Chapati with Ghee", category = "Breads", servingDescription = "1 medium + 1/2 tsp ghee", calories = 126, proteinGrams = 3.4, carbsGrams = 19.6, fatsGrams = 3.4),
    SavedFoodEntity(name = "Jowar Bhakri / Roti", category = "Breads", servingDescription = "1 medium (45g)", calories = 115, proteinGrams = 3.2, carbsGrams = 23.0, fatsGrams = 0.8),
    SavedFoodEntity(name = "Ragi Mudde / Ball", category = "Breads", servingDescription = "1 medium ball (150g)", calories = 165, proteinGrams = 3.6, carbsGrams = 35.0, fatsGrams = 0.9),
    SavedFoodEntity(name = "Plain Paratha (Oil)", category = "Breads", servingDescription = "1 medium (70g)", calories = 210, proteinGrams = 4.6, carbsGrams = 28.0, fatsGrams = 8.8),
    SavedFoodEntity(name = "Aloo Paratha", category = "Breads", servingDescription = "1 medium (120g)", calories = 290, proteinGrams = 6.2, carbsGrams = 42.0, fatsGrams = 10.5),
    SavedFoodEntity(name = "Butter Naan", category = "Breads", servingDescription = "1 restaurant piece", calories = 295, proteinGrams = 7.8, carbsGrams = 46.0, fatsGrams = 9.0),

    // South Indian Tiffins
    SavedFoodEntity(name = "Idli (Steamed)", category = "Tiffins", servingDescription = "2 medium idlis (120g)", calories = 118, proteinGrams = 3.8, carbsGrams = 24.4, fatsGrams = 0.6),
    SavedFoodEntity(name = "Plain Dosa", category = "Tiffins", servingDescription = "1 medium crisp dosa", calories = 168, proteinGrams = 3.9, carbsGrams = 29.0, fatsGrams = 3.7),
    SavedFoodEntity(name = "Masala Dosa", category = "Tiffins", servingDescription = "1 restaurant dosa", calories = 360, proteinGrams = 7.5, carbsGrams = 53.0, fatsGrams = 13.0),
    SavedFoodEntity(name = "Set Dosa", category = "Tiffins", servingDescription = "2 soft dosas (140g)", calories = 235, proteinGrams = 5.4, carbsGrams = 40.0, fatsGrams = 5.8),
    SavedFoodEntity(name = "Ghee Karam Dosa", category = "Tiffins", servingDescription = "1 crisp dosa w/ ghee", calories = 345, proteinGrams = 5.8, carbsGrams = 44.0, fatsGrams = 16.0),
    SavedFoodEntity(name = "Pesarattu (Moong Dosa)", category = "Tiffins", servingDescription = "1 medium dosa", calories = 185, proteinGrams = 8.4, carbsGrams = 27.0, fatsGrams = 4.6),
    SavedFoodEntity(name = "Rava Upma", category = "Tiffins", servingDescription = "1 bowl (200g)", calories = 225, proteinGrams = 5.2, carbsGrams = 34.0, fatsGrams = 7.2),
    SavedFoodEntity(name = "Vegetable Poha", category = "Tiffins", servingDescription = "1 bowl (180g)", calories = 215, proteinGrams = 4.5, carbsGrams = 36.0, fatsGrams = 5.8),
    SavedFoodEntity(name = "Medu Vada", category = "Tiffins", servingDescription = "1 medium vada (65g)", calories = 195, proteinGrams = 4.8, carbsGrams = 20.5, fatsGrams = 10.2),
    SavedFoodEntity(name = "Coconut Chutney", category = "Sides", servingDescription = "2 tbsp (40g)", calories = 78, proteinGrams = 1.2, carbsGrams = 3.2, fatsGrams = 6.9),
    SavedFoodEntity(name = "Sambar", category = "Dal & Curries", servingDescription = "1 katori (150 ml)", calories = 88, proteinGrams = 4.1, carbsGrams = 13.0, fatsGrams = 2.1),

    // Rice & Meals
    SavedFoodEntity(name = "Steamed White Rice", category = "Rice", servingDescription = "1 cup cooked (150g)", calories = 195, proteinGrams = 4.0, carbsGrams = 42.5, fatsGrams = 0.4),
    SavedFoodEntity(name = "Cooked Brown Rice", category = "Rice", servingDescription = "1 cup cooked (150g)", calories = 178, proteinGrams = 4.2, carbsGrams = 36.5, fatsGrams = 1.5),
    SavedFoodEntity(name = "Jeera Rice", category = "Rice", servingDescription = "1 cup cooked (160g)", calories = 248, proteinGrams = 4.2, carbsGrams = 41.0, fatsGrams = 7.4),
    SavedFoodEntity(name = "Curd Rice (Daddojanam)", category = "Rice", servingDescription = "1 bowl (220g)", calories = 265, proteinGrams = 7.8, carbsGrams = 39.0, fatsGrams = 8.4),
    SavedFoodEntity(name = "Hyderabadi Chicken Biryani", category = "Rice", servingDescription = "1 regular plate (320g)", calories = 510, proteinGrams = 24.0, carbsGrams = 56.0, fatsGrams = 21.0),
    SavedFoodEntity(name = "Vegetable Biryani", category = "Rice", servingDescription = "1 plate (280g)", calories = 385, proteinGrams = 8.5, carbsGrams = 58.0, fatsGrams = 12.8),
    SavedFoodEntity(name = "Khichdi (Moong Dal)", category = "Rice", servingDescription = "1 bowl (220g)", calories = 230, proteinGrams = 8.2, carbsGrams = 38.0, fatsGrams = 5.0),

    // Dals & Curries
    SavedFoodEntity(name = "Dal Tadka (Home-style)", category = "Dal & Curries", servingDescription = "1 katori (160g)", calories = 158, proteinGrams = 7.6, carbsGrams = 19.5, fatsGrams = 5.4),
    SavedFoodEntity(name = "Dal Fry (Restaurant)", category = "Dal & Curries", servingDescription = "1 katori (170g)", calories = 225, proteinGrams = 8.1, carbsGrams = 21.0, fatsGrams = 12.0),
    SavedFoodEntity(name = "Rajma Masala", category = "Dal & Curries", servingDescription = "1 katori (160g)", calories = 190, proteinGrams = 8.8, carbsGrams = 27.0, fatsGrams = 5.2),
    SavedFoodEntity(name = "Chana Masala / Chole", category = "Dal & Curries", servingDescription = "1 katori (160g)", calories = 215, proteinGrams = 8.9, carbsGrams = 28.0, fatsGrams = 7.4),
    SavedFoodEntity(name = "Palak Paneer", category = "Dal & Curries", servingDescription = "1 katori (170g)", calories = 265, proteinGrams = 12.8, carbsGrams = 9.0, fatsGrams = 20.0),
    SavedFoodEntity(name = "Paneer Butter Masala", category = "Dal & Curries", servingDescription = "1 katori (170g)", calories = 355, proteinGrams = 12.0, carbsGrams = 14.0, fatsGrams = 28.0),
    SavedFoodEntity(name = "Paneer Bhurji", category = "Dal & Curries", servingDescription = "1 bowl (120g)", calories = 275, proteinGrams = 17.5, carbsGrams = 6.5, fatsGrams = 20.0),
    SavedFoodEntity(name = "Chicken Curry (Home-style)", category = "Dal & Curries", servingDescription = "1 bowl (180g)", calories = 265, proteinGrams = 26.0, carbsGrams = 7.5, fatsGrams = 14.5),
    SavedFoodEntity(name = "Chicken Tikka (Grilled)", category = "Protein", servingDescription = "6 pieces (150g)", calories = 248, proteinGrams = 34.0, carbsGrams = 4.2, fatsGrams = 10.2),
    SavedFoodEntity(name = "Egg Curry (2 Boiled Eggs)", category = "Dal & Curries", servingDescription = "1 bowl w/ 2 eggs", calories = 258, proteinGrams = 14.2, carbsGrams = 9.5, fatsGrams = 18.0),
    SavedFoodEntity(name = "Soya Chunks Stir Fry", category = "Protein", servingDescription = "50g dry weight cooked", calories = 195, proteinGrams = 26.0, carbsGrams = 16.5, fatsGrams = 2.8),

    // Dairy & Everyday Protein
    SavedFoodEntity(name = "Curd / Dahi (Toned)", category = "Dairy", servingDescription = "200g bowl", calories = 120, proteinGrams = 7.6, carbsGrams = 9.6, fatsGrams = 5.8),
    SavedFoodEntity(name = "Curd / Dahi (Full Cream)", category = "Dairy", servingDescription = "200g bowl", calories = 168, proteinGrams = 7.0, carbsGrams = 9.0, fatsGrams = 11.4),
    SavedFoodEntity(name = "Greek Yogurt (Plain)", category = "Dairy", servingDescription = "100g cup", calories = 78, proteinGrams = 9.8, carbsGrams = 4.0, fatsGrams = 2.4),
    SavedFoodEntity(name = "Low-Fat Paneer", category = "Protein", servingDescription = "100g raw", calories = 198, proteinGrams = 21.0, carbsGrams = 3.5, fatsGrams = 11.0),
    SavedFoodEntity(name = "Whole Boiled Egg", category = "Protein", servingDescription = "1 large egg (50g)", calories = 72, proteinGrams = 6.3, carbsGrams = 0.4, fatsGrams = 4.8),
    SavedFoodEntity(name = "Egg Whites (Boiled)", category = "Protein", servingDescription = "3 egg whites", calories = 51, proteinGrams = 10.8, carbsGrams = 0.7, fatsGrams = 0.2),
    SavedFoodEntity(name = "Grilled Chicken Breast", category = "Protein", servingDescription = "150g cooked", calories = 248, proteinGrams = 46.5, carbsGrams = 0.0, fatsGrams = 5.4),
    SavedFoodEntity(name = "Roasted Makhana (Plain)", category = "Snacks", servingDescription = "1 bowl (30g)", calories = 106, proteinGrams = 2.9, carbsGrams = 23.0, fatsGrams = 0.2),

    // Nuts, Seeds & Oats
    SavedFoodEntity(name = "Rolled Oats (Dry)", category = "Grains", servingDescription = "50g", calories = 190, proteinGrams = 6.5, carbsGrams = 33.5, fatsGrams = 3.5),
    SavedFoodEntity(name = "Chia Seeds", category = "Nuts & Seeds", servingDescription = "1 tbsp (12g)", calories = 58, proteinGrams = 2.0, carbsGrams = 5.0, fatsGrams = 3.7),
    SavedFoodEntity(name = "Pumpkin Seeds", category = "Nuts & Seeds", servingDescription = "1 tbsp (15g)", calories = 84, proteinGrams = 4.5, carbsGrams = 1.6, fatsGrams = 7.2),
    SavedFoodEntity(name = "Almonds (Raw/Soaked)", category = "Nuts & Seeds", servingDescription = "10 almonds (12g)", calories = 70, proteinGrams = 2.5, carbsGrams = 2.6, fatsGrams = 6.0),
    SavedFoodEntity(name = "Cashews", category = "Nuts & Seeds", servingDescription = "8 cashews (12g)", calories = 66, proteinGrams = 2.2, carbsGrams = 3.6, fatsGrams = 5.2),
    SavedFoodEntity(name = "Raisins (Kishmish)", category = "Nuts & Seeds", servingDescription = "1 tbsp (15g)", calories = 45, proteinGrams = 0.5, carbsGrams = 11.8, fatsGrams = 0.1),
    SavedFoodEntity(name = "Peanut Butter (Unsweetened)", category = "Nuts & Seeds", servingDescription = "1 tbsp (16g)", calories = 94, proteinGrams = 4.0, carbsGrams = 3.2, fatsGrams = 8.0),

    // Popular Street / Restaurant
    SavedFoodEntity(name = "Chicken Shawarma Roll", category = "Street Food", servingDescription = "1 regular kuboos roll", calories = 420, proteinGrams = 26.0, carbsGrams = 38.0, fatsGrams = 18.0),
    SavedFoodEntity(name = "Samosa (Potato)", category = "Street Food", servingDescription = "1 medium piece (85g)", calories = 252, proteinGrams = 4.5, carbsGrams = 30.0, fatsGrams = 12.8),
    SavedFoodEntity(name = "Pav Bhaji (2 Pav w/ Butter)", category = "Street Food", servingDescription = "1 plate", calories = 520, proteinGrams = 11.0, carbsGrams = 68.0, fatsGrams = 22.0),
    SavedFoodEntity(name = "Banana (Medium)", category = "Fruits", servingDescription = "1 medium (118g)", calories = 105, proteinGrams = 1.3, carbsGrams = 27.0, fatsGrams = 0.4),
  )

  val defaultSavedMeals: List<SavedMealEntity> = listOf(
    SavedMealEntity(
      name = "Power Protein Oat Bowl",
      itemsSummary = "50g oats, 1 scoop whey, 1 tbsp chia, 1 tbsp pumpkin seeds, 10 almonds, 8 cashews, 1 tbsp raisins",
      mealSlot = "BREAKFAST",
      totalCalories = 633,
      totalProteinGrams = 41.7,
      totalCarbsGrams = 61.0,
      totalFatsGrams = 27.2,
      isFavorite = true,
    ),
    SavedMealEntity(
      name = "2 Chapatis + Curd + Jaggery Coffee",
      itemsSummary = "2 phulkas (no ghee), 200g toned curd, 1 cup coffee with jaggery",
      mealSlot = "DINNER",
      totalCalories = 420,
      totalProteinGrams = 17.6,
      totalCarbsGrams = 63.3,
      totalFatsGrams = 10.0,
      isFavorite = true,
    ),
    SavedMealEntity(
      name = "Idli Sambar Breakfast",
      itemsSummary = "3 steamed idlis, 1.5 katori sambar, 2 tbsp coconut chutney",
      mealSlot = "BREAKFAST",
      totalCalories = 387,
      totalProteinGrams = 13.0,
      totalCarbsGrams = 59.3,
      totalFatsGrams = 11.0,
      isFavorite = false,
    ),
    SavedMealEntity(
      name = "High-Protein Chicken Bowl",
      itemsSummary = "150g grilled chicken breast, 1 cup steamed rice, 1 katori dal tadka",
      mealSlot = "LUNCH",
      totalCalories = 601,
      totalProteinGrams = 58.1,
      totalCarbsGrams = 62.0,
      totalFatsGrams = 11.2,
      isFavorite = true,
    ),
  )
}
