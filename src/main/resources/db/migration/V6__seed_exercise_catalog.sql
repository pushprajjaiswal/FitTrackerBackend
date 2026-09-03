-- Starter exercise catalog. Global reference data, safe to seed via Flyway
-- (unlike user-owned workout plans/sessions, which must only ever be created
-- through the API).
INSERT INTO exercises (id, name, muscle_group, equipment, description)
VALUES
    ('a1e6a6a0-0001-4e11-8f1a-000000000001', 'Bench press', 'CHEST', 'Barbell',
     'Lie flat, lower the bar to chest height, press back up in a controlled line.'),
    ('a1e6a6a0-0001-4e11-8f1a-000000000002', 'Incline DB press', 'CHEST', 'Dumbbell',
     'Press dumbbells up and slightly inward on an inclined bench.'),
    ('a1e6a6a0-0001-4e11-8f1a-000000000003', 'Seated shoulder press', 'SHOULDERS', 'Dumbbell',
     'Press dumbbells overhead from a seated position, brace the core first.'),
    ('a1e6a6a0-0001-4e11-8f1a-000000000004', 'Lateral raise', 'SHOULDERS', 'Dumbbell',
     'Raise dumbbells out to the sides to shoulder height, slight elbow bend.'),
    ('a1e6a6a0-0001-4e11-8f1a-000000000005', 'Rope pressdown', 'TRICEPS', 'Cable',
     'Push the rope down and apart, keeping elbows pinned to your sides.'),
    ('a1e6a6a0-0001-4e11-8f1a-000000000006', 'Barbell row', 'BACK', 'Barbell',
     'Hinge at the hips, row the bar into the lower ribs.'),
    ('a1e6a6a0-0001-4e11-8f1a-000000000007', 'Pull-up', 'BACK', 'Bodyweight',
     'Pull chin over the bar, control the descent.'),
    ('a1e6a6a0-0001-4e11-8f1a-000000000008', 'Bicep curl', 'BICEPS', 'Dumbbell',
     'Curl dumbbells up without swinging the torso.'),
    ('a1e6a6a0-0001-4e11-8f1a-000000000009', 'Squat', 'QUADS', 'Barbell',
     'Bar on the back, squat to depth, drive through the heels.'),
    ('a1e6a6a0-0001-4e11-8f1a-00000000000a', 'Romanian deadlift', 'HAMSTRINGS', 'Barbell',
     'Hinge at the hips with a slight knee bend, feel the stretch in the hamstrings.'),
    ('a1e6a6a0-0001-4e11-8f1a-00000000000b', 'Calf raise', 'CALVES', 'Machine',
     'Rise onto the toes, pause, lower under control.'),
    ('a1e6a6a0-0001-4e11-8f1a-00000000000c', 'Deadlift', 'BACK', 'Barbell',
     'Hinge and pull the bar from the floor, keeping it close to the shins.'),
    ('a1e6a6a0-0001-4e11-8f1a-00000000000d', 'Overhead press', 'SHOULDERS', 'Barbell',
     'Press the bar from shoulder height to full lockout overhead.');
