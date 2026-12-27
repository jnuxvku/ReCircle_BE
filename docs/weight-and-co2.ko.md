# 무게와 CO₂e 계산 근거

[English](weight-and-co2.md)

앱에 나오는 무게와 CO₂e 숫자를 어떻게 계산하는지, 어떤 자료를 썼는지 정리한 문서입니다.

## 한눈에 보기

```
추정 무게  = 개수 × 물건 1개의 평균 무게
CO₂e 감축 = 무게 × 재질별 계수
```

| 단계 | 누가 | 결과 |
|---|---|---|
| 물건 종류 | AI가 사진으로 판별, 사용자가 수정 가능 | 재질, 1개 평균 무게 |
| 개수 | 사용자가 입력 | 추정 무게 |
| 수거 | 수거자가 무게 수정 가능 | 임팩트에 **추정치**로 바로 반영 |
| 반입 | 고물상 저울 (선택) | 잰 값으로 바뀌고 **확정**으로 표시 |

예: PET병 10개 = 10 × 0.025kg = 0.25kg, CO₂e = 0.25 × 1.17 ≈ **0.29kg**

저울로 여러 건을 한꺼번에 재면, 각 건의 추정 무게 비율로 나눕니다.

## 왜 사진으로 바로 무게를 재지 않나

사진에는 크기 기준이 없습니다. 같은 병도 가까이서 찍으면 크게 나옵니다. 찾아본 연구는 이렇습니다.

| 연구 | 방법 | 결과 | 우리 앱에 주는 의미 |
|---|---|---|---|
| Utomo 외 (2026), JSCE 7(3) [1] | YOLOv8n으로 플라스틱을 찾고, 상자 크기로 무게를 예측. 무게 데이터 700개 | 평균 오차 4.28g, R² 95.5% | 카메라 거리와 각도를 **고정한 조건**의 결과. 저자들도 다른 거리나 각도에서의 정확도는 주장하지 않음 |
| Islam 외 (2026), arXiv [2] | 사진 + 물체 크기 + 카메라 거리와 높이. 10,421쌍 | 평균 절대 백분율 오차 6.39% | 3.5~3,450kg의 상업·산업 폐기물이 대상이고 **사진 외의 정보가 필요**. 초록만 확인함 |
| Smith & Turrell (2021), Front. Mar. Sci. [3] | 해변 쓰레기를 주워 저울로 측정 | 음료 용기 59개 평균 24.5g, 중앙값 22.4g | 개수를 무게로 바꿀 때 쓸 **1개 평균값** |

그래서 AI는 종류만 맞히고, 무게는 개수와 평균 무게로 추정합니다. 폰 사진으로 바로 재려면 크기를 아는 물건을 함께 찍거나 깊이 센서를 써야 하고, 우리 환경에서 잰 데이터도 필요합니다.

## 1개 평균 무게

값은 [`items.csv`](../src/main/resources/ai/items.csv)에 있습니다.

| 물건 | 값 | 근거 |
|---|---|---|
| 음료수병 | 25g | [3]의 평균 24.5g. 스코틀랜드 해변 자료이고 병 외의 음료 용기도 포함 |
| 캔 | 13g | 330~355ml 알루미늄 캔 약 12~14g. 웹 검색 결과를 참고했고 원문은 확인하지 않음 [4] |
| 그 외 | 어림값 | 근거 없음. **Data 팀이 다낭에서 직접 재서 바꿔야 함** |

## CO₂e 계수

미국 환경보호청(EPA)의 WARM v16(2023년 12월)을 씁니다. 매립하는 대신 재활용했을 때(음식물은 퇴비화) 줄어드는 양입니다.

```
계수 = (매립 배출량 − 재활용 배출량) ÷ 0.907185
```

원본 단위는 1 short ton(907.185kg)당 CO₂e 톤이라, 0.907185로 나누면 1kg당 kg이 됩니다. 재활용 값이 음수면 배출이 줄어든다는 뜻입니다.

| 재질 | WARM 항목 | 매립 | 재활용 | 계수 (kg CO₂e/kg) | 출처 |
|---|---|---|---|---|---|
| PET | PET | 0.02 | −1.04 | **1.17** | [5] 표 5-3 |
| 골판지 | Corrugated Containers | 0.18 | −3.14 | **3.66** | [5] 표 3-7 |
| 종이 | Mixed Paper (general) | 0.07 | −3.55 | **3.99** | [5] 표 3-7 |
| 알루미늄 | Aluminum Cans | 0.02 | −9.13 | **10.09** | [5] 표 2-7 |
| 음식물 | Food Waste | 0.50 | −0.15 (퇴비화) | **0.72** | [6] 표 1-10 |
| 기타 | 없음 | – | – | **0** | 유리, 고철, 플라스틱 등이 섞여 있어 계산하지 않음 |

코드 위치: BE [`Material.java`](../src/main/java/com/recircle/post/Material.java), FE `src/data.ts`의 `FACTOR`. **바꿀 때는 두 곳을 함께 고쳐야 합니다.**

## 한계

- **미국 평균값입니다.** 다낭의 매립지, 전력, 재활용 공정과 다를 수 있습니다. 발표할 때 밝혀 주세요.
- 매립을 기준으로 비교합니다. 소각과 비교하면 값이 달라집니다.
- 수거자의 오토바이 이동에서 나오는 배출은 빼지 않았습니다.
- 추정 무게는 평균이라, 물건 하나하나의 실제 무게와는 다릅니다.

## 앞으로 할 일

1. 다낭에서 자주 나오는 물건을 종류별로 20~30개씩 재서 `items.csv`에 넣기
2. 저울로 잰 값과 추정치를 비교해 오차 구하기 (앱에 두 값이 모두 저장됩니다)
3. 유리, 고철, HDPE를 별도 재질로 나누기 (WARM에 계수가 있습니다)

## 출처

1. Utomo, A. D. 외 (2026). Computer Vision-Based Plastic Waste Detection and Weight Estimation. *JSCE*, 7(3), 322–333. https://doi.org/10.61628/jsce.v7i3.2755
2. Islam, M. A. 외 (2026). Learning to Weigh Waste. arXiv:2603.00931. https://arxiv.org/abs/2603.00931
3. Smith, L., & Turrell, W. R. (2021). Monitoring Plastic Beach Litter by Number or by Weight: The Implications of Fragmentation. *Frontiers in Marine Science*, 8, 702570. https://doi.org/10.3389/fmars.2021.702570
4. Metabolic, *Recycling Unpacked*, 부록. https://www.cancentral.com/wp-content/uploads/2023/01/Metabolic_Report_RecyclingUnpacked_Appendix.pdf
5. US EPA (2023). WARM v16, Containers, Packaging, and Non-Durable Good Materials Chapters. EPA-530-R-23-021. https://www.epa.gov/system/files/documents/2023-12/warm_containers_packaging_and_non-durable_goods_materials_v16_dec.pdf
6. US EPA (2023). WARM v16, Organic Materials Chapters. EPA-530-R-23-019. https://www.epa.gov/system/files/documents/2023-12/warm_organic_materials_v16_dec.pdf
