# How weight and CO₂e are calculated

[한국어](weight-and-co2.ko.md)

Where the weights and CO₂e numbers in the app come from.

## In short

```
estimated weight = count × average weight of one item
CO₂e avoided     = weight × factor of the material
```

| Step | Who | Result |
|---|---|---|
| Kind of item | The AI, from the photo. The user can correct it | Material and average weight |
| Count | The user | Estimated weight |
| Pickup | The collector can correct the weight | Counts in the impact at once, as an **estimate** |
| Drop-off | The dealer's scale (optional) | Replaces the estimate and is shown as **confirmed** |

Example: 10 PET bottles = 10 × 0.025 kg = 0.25 kg, CO₂e = 0.25 × 1.17 ≈ **0.29 kg**

When several pickups are weighed together, each gets a share in proportion to its estimate.

## Why the photo is not used to weigh

A photo has no scale: the same bottle looks bigger from closer up. What the studies say:

| Study | Method | Result | What it means for us |
|---|---|---|---|
| Utomo et al. (2026), JSCE 7(3) [1] | YOLOv8n finds the plastic, the box size predicts the weight. 700 weighed samples | Mean error 4.28 g, R² 95.5% | Measured with a **fixed camera distance and angle**. The authors claim nothing for other distances or angles |
| Islam et al. (2026), arXiv [2] | Photo + object dimensions + camera distance and height. 10,421 pairs | Mean absolute percentage error 6.39% | For commercial and industrial waste of 3.5 to 3,450 kg, and it **needs more than a photo**. Only the abstract was read |
| Smith & Turrell (2021), Front. Mar. Sci. [3] | Beach litter collected and weighed on scales | 59 drink containers: mean 24.5 g, median 22.4 g | An **average per item**, to turn counts into weight |

So the AI only names the item, and the weight is estimated from the count. Weighing from a phone photo would need an object of known size in the picture or a depth sensor, plus data weighed in our own setting.

## Average weight of one item

The values are in [`items.csv`](../src/main/resources/ai/items.csv).

| Item | Value | Basis |
|---|---|---|
| Drink bottle | 25 g | Mean of 24.5 g in [3]. From Scottish beaches, and it includes other drink containers |
| Can | 13 g | About 12 to 14 g for 330 to 355 ml aluminium cans. From web search results, the source itself was not checked [4] |
| Everything else | A guess | No source. **The Data team should weigh items in Da Nang and replace these** |

## CO₂e factors

From WARM v16 (December 2023) of the US Environmental Protection Agency: what is avoided by recycling (food: composting) instead of landfilling.

```
factor = (landfilling − recycling) ÷ 0.907185
```

WARM gives metric tons of CO₂e per short ton (907.185 kg), so dividing by 0.907185 gives kg per kg. A negative recycling value means emissions go down.

| Material | WARM entry | Landfilling | Recycling | Factor (kg CO₂e/kg) | Source |
|---|---|---|---|---|---|
| PET | PET | 0.02 | −1.04 | **1.17** | [5] Exhibit 5-3 |
| Cardboard | Corrugated Containers | 0.18 | −3.14 | **3.66** | [5] Exhibit 3-7 |
| Paper | Mixed Paper (general) | 0.07 | −3.55 | **3.99** | [5] Exhibit 3-7 |
| Aluminium | Aluminum Cans | 0.02 | −9.13 | **10.09** | [5] Exhibit 2-7 |
| Food | Food Waste | 0.50 | −0.15 (composting) | **0.72** | [6] Exhibit 1-10 |
| Other | None | – | – | **0** | Mixes glass, metal, plastics and more, so nothing is claimed |

In the code: [`Material.java`](../src/main/java/com/recircle/post/Material.java) here and `FACTOR` in `src/data.ts` of the frontend. **Change both together.**

## Limits

- **These are US averages.** Landfills, electricity and recycling in Da Nang may differ. Say so when presenting the numbers.
- The comparison is with landfilling. Compared with incineration the numbers change.
- Emissions from the collector's motorbike are not subtracted.
- Estimates use averages, so a single item can weigh more or less.

## Next steps

1. Weigh 20 to 30 of each common item in Da Nang and put the averages in `items.csv`
2. Compare scale readings with the estimates to find the error (the app stores both)
3. Give glass, steel and HDPE their own material (WARM has factors for them)

## Sources

1. Utomo, A. D., et al. (2026). Computer Vision-Based Plastic Waste Detection and Weight Estimation. *JSCE*, 7(3), 322–333. https://doi.org/10.61628/jsce.v7i3.2755
2. Islam, M. A., et al. (2026). Learning to Weigh Waste. arXiv:2603.00931. https://arxiv.org/abs/2603.00931
3. Smith, L., & Turrell, W. R. (2021). Monitoring Plastic Beach Litter by Number or by Weight: The Implications of Fragmentation. *Frontiers in Marine Science*, 8, 702570. https://doi.org/10.3389/fmars.2021.702570
4. Metabolic, *Recycling Unpacked*, appendix. https://www.cancentral.com/wp-content/uploads/2023/01/Metabolic_Report_RecyclingUnpacked_Appendix.pdf
5. US EPA (2023). WARM v16, Containers, Packaging, and Non-Durable Good Materials Chapters. EPA-530-R-23-021. https://www.epa.gov/system/files/documents/2023-12/warm_containers_packaging_and_non-durable_goods_materials_v16_dec.pdf
6. US EPA (2023). WARM v16, Organic Materials Chapters. EPA-530-R-23-019. https://www.epa.gov/system/files/documents/2023-12/warm_organic_materials_v16_dec.pdf
