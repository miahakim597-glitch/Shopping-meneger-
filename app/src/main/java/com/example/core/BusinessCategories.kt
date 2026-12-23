package com.example.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Store
import androidx.compose.ui.graphics.vector.ImageVector

data class BusinessCategoryPreset(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val icon: ImageVector,
    val defaultUnits: List<String>,
    val subCategories: List<String>,
) {
    fun displayName(langCode: String): String = if (langCode == "bn") nameBn else nameEn
    fun displaySubtitle(langCode: String): String = if (langCode == "bn") subtitleBn else subtitleEn
}

object BusinessCategories {
    val all: List<BusinessCategoryPreset> = listOf(
        BusinessCategoryPreset(
            id = "MUDI",
            nameBn = "মুদি দোকান",
            nameEn = "Grocery / Mudi",
            subtitleBn = "চাল, ডাল, তেল, মসলা ও নিত্যপণ্য",
            subtitleEn = "Rice, lentils, oil, spices & staples",
            icon = Icons.Default.LocalGroceryStore,
            defaultUnits = listOf("kg", "ltr", "pcs", "pkt", "bag"),
            subCategories = listOf("চাল ও ডাল", "তেল ও ঘি", "মসলা", "স্ন্যাকস", "পানীয়"),
        ),
        BusinessCategoryPreset(
            id = "ELECTRIC",
            nameBn = "ইলেকট্রিক ও হার্ডওয়্যার",
            nameEn = "Electric & Hardware",
            subtitleBn = "তার, সুইচ, LED বাল্ব, ব্রেকার ও টুলস",
            subtitleEn = "Wires, switches, LED bulbs & tools",
            icon = Icons.Default.ElectricBolt,
            defaultUnits = listOf("pcs", "coil", "meter", "box", "set"),
            subCategories = listOf("LED ও লাইটিং", "কেবল ও তার", "সুইচ ও সকেট", "ফ্যান ও মোটর", "হার্ডওয়্যার টুলস"),
        ),
        BusinessCategoryPreset(
            id = "PHARMACY",
            nameBn = "ফার্মেসি ও মেডিসিন",
            nameEn = "Pharmacy & Medical",
            subtitleBn = "ট্যাবলেট, সিরাপ, ব্যাচ ও মেয়াদ ট্র্যাকিং",
            subtitleEn = "Medicines with batch & expiry control",
            icon = Icons.Default.LocalPharmacy,
            defaultUnits = listOf("strip", "box", "bottle", "pcs"),
            subCategories = listOf("ট্যাবলেট", "সিরাপ", "অ্যান্টিবায়োটিক", "সার্জিক্যাল", "শিশু খাদ্য"),
        ),
        BusinessCategoryPreset(
            id = "FASHION",
            nameBn = "কাপড় ও ফ্যাশন",
            nameEn = "Fashion & Garments",
            subtitleBn = "শার্ট, পাঞ্জাবি, শাড়ি, সাইজ ও কালার",
            subtitleEn = "Clothing with size & color variants",
            icon = Icons.Default.Checkroom,
            defaultUnits = listOf("pcs", "pair", "set", "yard"),
            subCategories = listOf("পুরুষদের পোশাক", "মহিলাদের পোশাক", "শিশুদের পোশাক", "জুতা ও এক্সেসরিজ"),
        ),
        BusinessCategoryPreset(
            id = "MOBILE",
            nameBn = "মোবাইল ও ইলেকট্রনিক্স",
            nameEn = "Mobile & Electronics",
            subtitleBn = "হ্যান্ডসেট, চার্জার, ওয়ারেন্টি ও সার্ভিস",
            subtitleEn = "Phones, chargers, gadgets & warranty",
            icon = Icons.Default.PhoneAndroid,
            defaultUnits = listOf("pcs", "box", "set"),
            subCategories = listOf("স্মার্টফোন", "চার্জার ও কেবল", "ইয়ারফোন", "গ্যাজেটস"),
        ),
        BusinessCategoryPreset(
            id = "RESTAURANT",
            nameBn = "রেস্টুরেন্ট ও ফাস্ট ফুড",
            nameEn = "Restaurant & Cafe",
            subtitleBn = "খাবার, পানীয়, ডেলিভারি ও দৈনিক সেলস",
            subtitleEn = "Food menu, drinks & quick billing",
            icon = Icons.Default.Restaurant,
            defaultUnits = listOf("plate", "cup", "pcs", "box"),
            subCategories = listOf("মেইন ডিশ", "ফাস্ট ফুড", "চা ও কফি", "ডেজার্ট"),
        ),
        BusinessCategoryPreset(
            id = "STATIONERY",
            nameBn = "স্টেশনারি ও বুক শপ",
            nameEn = "Stationery & Books",
            subtitleBn = "খাতা, কলম, বই ও অফিস সামগ্রী",
            subtitleEn = "Notebooks, pens, books & office supplies",
            icon = Icons.Default.MenuBook,
            defaultUnits = listOf("pcs", "dozen", "ream", "pkt"),
            subCategories = listOf("কলম ও পেন্সিল", "খাতা ও কাগজ", "বই", "অফিস সামগ্রী"),
        ),
        BusinessCategoryPreset(
            id = "COSMETICS",
            nameBn = "কসমেটিক্স ও বিউটি",
            nameEn = "Cosmetics & Beauty",
            subtitleBn = "স্কিনকেয়ার, পারফিউম ও মেকআপ",
            subtitleEn = "Skincare, perfumes & beauty items",
            icon = Icons.Default.FaceRetouchingNatural,
            defaultUnits = listOf("pcs", "bottle", "box", "set"),
            subCategories = listOf("স্কিনকেয়ার", "হেয়ার কেয়ার", "পারফিউম", "মেকআপ"),
        ),
        BusinessCategoryPreset(
            id = "AGRO",
            nameBn = "কৃষি, সার ও বীজ",
            nameEn = "Agro, Fertilizer & Seeds",
            subtitleBn = "বীজ, সার, কীটনাশক ও কৃষি যন্ত্রপাতি",
            subtitleEn = "Seeds, fertilizer & farm supplies",
            icon = Icons.Default.Agriculture,
            defaultUnits = listOf("kg", "bag", "bottle", "pkt"),
            subCategories = listOf("বীজ", "সার", "কীটনাশক", "খাদ্য"),
        ),
        BusinessCategoryPreset(
            id = "BAKERY",
            nameBn = "বেকারি ও মিষ্টি",
            nameEn = "Bakery & Sweets",
            subtitleBn = "কেক, বিস্কুট, পাউরুটি ও মিষ্টান্ন",
            subtitleEn = "Cakes, biscuits, bread & sweets",
            icon = Icons.Default.BakeryDining,
            defaultUnits = listOf("kg", "pcs", "box", "pkt"),
            subCategories = listOf("কেক", "মিষ্টি", "বিস্কুট", "পাউরুটি"),
        ),
        BusinessCategoryPreset(
            id = "AUTO_PARTS",
            nameBn = "মোটর পার্টস ও সার্ভিস",
            nameEn = "Auto Parts & Workshop",
            subtitleBn = "ইঞ্জিন অয়েল, টায়ার ও স্পেয়ার পার্টস",
            subtitleEn = "Engine oil, tires & spare parts",
            icon = Icons.Default.Build,
            defaultUnits = listOf("pcs", "ltr", "set", "pair"),
            subCategories = listOf("ইঞ্জিন অয়েল", "ব্রেক ও ক্লাচ", "টায়ার", "অ্যাক্সেসরিজ"),
        ),
        BusinessCategoryPreset(
            id = "GENERAL",
            nameBn = "সাধারণ ব্যবসা",
            nameEn = "General Store",
            subtitleBn = "যেকোনো খুচরা ও পাইকারি দোকান",
            subtitleEn = "Any retail or wholesale shop",
            icon = Icons.Default.Store,
            defaultUnits = listOf("pcs", "kg", "ltr", "box", "dozen"),
            subCategories = listOf("সাধারণ পণ্য", "পাইকারি", "এক্সেসরিজ"),
        ),
    )

    fun byId(id: String): BusinessCategoryPreset =
        all.firstOrNull { it.id == id } ?: all.last()
}
