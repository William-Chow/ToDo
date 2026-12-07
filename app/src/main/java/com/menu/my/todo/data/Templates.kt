package com.menu.my.todo.data

import androidx.annotation.StringRes
import com.menu.my.todo.R
import com.menu.my.todo.model.AreaIcons
import com.menu.my.todo.model.FreqUnit

/**
 * The starter plan: rooms and the chores most homes do in them, with a sensible default interval.
 * Names are string resources so that a plan is created in the phone's language; once created they are
 * plain text the user owns and can rename.
 */
data class ChoreTemplate(@StringRes val name: Int, val every: Int, val unit: FreqUnit = FreqUnit.DAYS)

data class RoomTemplate(
    val key: String,
    @StringRes val name: Int,
    val icon: String,
    val chores: List<ChoreTemplate>,
    /** Ticked on the setup screen to begin with. */
    val suggested: Boolean = true
)

object Templates {
    val rooms = listOf(
        RoomTemplate(
            "kitchen", R.string.room_kitchen, AreaIcons.KITCHEN, listOf(
                ChoreTemplate(R.string.chore_wash_dishes, 1),
                ChoreTemplate(R.string.chore_wipe_counters, 1),
                ChoreTemplate(R.string.chore_take_out_trash, 2),
                ChoreTemplate(R.string.chore_clean_sink, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_mop_kitchen, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_clear_fridge, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_clean_microwave, 2, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_clean_cooker_hood, 1, FreqUnit.MONTHS)
            )
        ),
        RoomTemplate(
            "bathroom", R.string.room_bathroom, AreaIcons.BATHROOM, listOf(
                ChoreTemplate(R.string.chore_clean_toilet, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_scrub_shower, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_clean_mirror_sink, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_wash_towels, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_clean_drain, 1, FreqUnit.MONTHS)
            )
        ),
        RoomTemplate(
            "bedroom", R.string.room_bedroom, AreaIcons.BEDROOM, listOf(
                ChoreTemplate(R.string.chore_make_bed, 1),
                ChoreTemplate(R.string.chore_change_sheets, 2, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_dust_surfaces, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_sweep_bedroom, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_wash_pillows, 3, FreqUnit.MONTHS)
            )
        ),
        RoomTemplate(
            "living", R.string.room_living, AreaIcons.LIVING, listOf(
                ChoreTemplate(R.string.chore_tidy_up, 1),
                ChoreTemplate(R.string.chore_sweep_floor, 2),
                ChoreTemplate(R.string.chore_mop_floor, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_dust_shelves, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_clean_fan, 1, FreqUnit.MONTHS),
                ChoreTemplate(R.string.chore_wash_curtains, 3, FreqUnit.MONTHS)
            )
        ),
        RoomTemplate(
            "laundry", R.string.room_laundry, AreaIcons.LAUNDRY, listOf(
                ChoreTemplate(R.string.chore_do_laundry, 2),
                ChoreTemplate(R.string.chore_fold_clothes, 2),
                ChoreTemplate(R.string.chore_iron_clothes, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_clean_washer, 1, FreqUnit.MONTHS)
            )
        ),
        RoomTemplate(
            "home", R.string.room_whole_home, AreaIcons.HOME, listOf(
                ChoreTemplate(R.string.chore_standing_water, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_wipe_switches, 2, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_clean_aircon, 1, FreqUnit.MONTHS),
                ChoreTemplate(R.string.chore_clean_windows, 1, FreqUnit.MONTHS)
            )
        ),
        RoomTemplate(
            "garden", R.string.room_garden, AreaIcons.GARDEN, listOf(
                ChoreTemplate(R.string.chore_water_plants, 2),
                ChoreTemplate(R.string.chore_sweep_porch, 1, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_cut_grass, 2, FreqUnit.WEEKS)
            ),
            suggested = false
        ),
        RoomTemplate(
            "car", R.string.room_car, AreaIcons.CAR, listOf(
                ChoreTemplate(R.string.chore_wash_car, 2, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_vacuum_car, 1, FreqUnit.MONTHS),
                ChoreTemplate(R.string.chore_check_tyres, 1, FreqUnit.MONTHS)
            ),
            suggested = false
        ),
        RoomTemplate(
            "pets", R.string.room_pets, AreaIcons.PETS, listOf(
                ChoreTemplate(R.string.chore_pet_water, 1),
                ChoreTemplate(R.string.chore_litter_box, 1),
                ChoreTemplate(R.string.chore_pet_bedding, 2, FreqUnit.WEEKS),
                ChoreTemplate(R.string.chore_bathe_pet, 1, FreqUnit.MONTHS)
            ),
            suggested = false
        )
    )
}
