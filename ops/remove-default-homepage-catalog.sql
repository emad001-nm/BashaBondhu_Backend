-- One-time cleanup for records created by DefaultServiceCategorySeeder and
-- DefaultHomepageDataSeeder. Rows stay in MySQL for history; they stop appearing
-- in public catalog responses until an administrator activates them again.
UPDATE `service_categories`
SET `active` = 0, `image_url` = NULL
WHERE `slug` IN (
  'electrical-services','electrical-wiring','fan-installation','light-installation',
  'switch-replacement','socket-repair','circuit-breaker-repair','electrical-troubleshooting',
  'plumbing-services','water-leakage-repair','tap-installation','basin-installation',
  'bathroom-plumbing','toilet-repair','water-tank-cleaning','pipe-installation',
  'ac-and-cooling-services','ac-servicing','ac-installation','ac-repair','ac-inspection',
  'cooling-problem-diagnosis','ac-relocation','appliance-repair','refrigerator-repair',
  'washing-machine-repair','television-repair','microwave-repair','water-purifier-repair',
  'small-appliance-repair','cleaning-services','full-home-cleaning','bathroom-cleaning',
  'kitchen-cleaning','sofa-cleaning','carpet-cleaning','office-cleaning','pest-control',
  'cockroach-control','termite-control','mosquito-control','bedbug-control','rodent-control',
  'carpentry','door-repair','furniture-repair','cabinet-installation','lock-installation',
  'furniture-assembly','painting-and-renovation','wall-painting','interior-painting',
  'tile-repair','wall-repair','minor-renovation','ceiling-repair','shifting-services',
  'home-shifting','office-shifting','furniture-moving','packing-services',
  'loading-and-unloading','general-maintenance','handyman-services','wall-drilling',
  'curtain-installation','shelf-installation','minor-home-repairs'
);

UPDATE `services`
SET `active` = 0
WHERE `slug` IN (
  'ac-jet-wash-servicing','electrical-fault-check-repair','plumbing-leak-faucet-repair',
  'full-home-deep-cleaning','refrigerator-inspection-repair','door-lock-hinge-repair',
  'interior-wall-painting','home-shifting-packing','wall-drilling-shelf-mounting'
);
