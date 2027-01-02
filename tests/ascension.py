"""Check both terrain families, the height profiles and Terra resource IDs."""
import json
from pathlib import Path
from zipfile import ZipFile

root = Path(__file__).resolve().parents[1]
with ZipFile(root / 'build/terra-profunda-1.21.1-7.4.2.jar') as jar:
    def read(path):
        return json.loads(jar.read('data/' + path + '.json'))

    files = set(jar.namelist())
    assert 'terra/Terra.class' in files
    assert b'modId="terra"' in jar.read('META-INF/neoforge.mods.toml')
    lang = json.loads(jar.read('assets/terra/lang/en_us.json'))
    biomes = {Path(f).stem for f in files if f.startswith('data/terra/worldgen/biome/')}
    assert len(biomes) == 13 and "high_peaks" in biomes
    assert all('biome.terra.' + name in lang for name in biomes)
    for sound in json.loads(jar.read('assets/terra/sounds.json')).values():
        if 'subtitle' in sound:
            assert sound['subtitle'] in lang
        for sample in sound['sounds']:
            name = sample if isinstance(sample, str) else sample['name']
            ns, path = name.split(':')
            assert ns == 'terra' and 'assets/terra/sounds/' + path + '.ogg' in files
    keys = read('minecraft/tags/worldgen/world_preset/normal')['values']
    assert len(set(keys)) == len(keys) == 8
    for preset_id in keys:
        namespace, path = preset_id.split(':')
        assert namespace == 'terra'
        preset = read('terra/worldgen/world_preset/' + path)
        dimension = preset['dimensions']['minecraft:overworld']
        source = dimension['generator']['biome_source']
        assert source['type'] == 'terra:strata'
        assert source['terrain']['shelf_islets'] is True
        assert source['blended_terrain'] and source['flat_oceans']
        assert set(source['layers']) <= {'terra:' + b for b in biomes}
        assert dimension['type'].startswith('terra:')
    for ocean in ('', '_large'):
        for nether in ('', '_vanilla'):
            key = 'ascension' + ocean + nether
            assert 'terra:' + key in keys
            preset = read('terra/worldgen/world_preset/' + key)
            world = preset['dimensions']['minecraft:overworld']
            assert world['type'] == 'terra:ascension_compact' + nether
            source = world['generator']['biome_source']
            assert source['terrain']['generation'] == 15
            assert source['terrain']['mountains'] == {'style': 'classic', 'alpine': True, 'living': True, 'highlands': True, 'erosion': True, 'river_banks': True, 'natural_valleys': True}
            assert source['compact_peaks'] and source['ascension'] and source['hadal']
            assert ('large_oceans' in source) == bool(ocean)
            assert source.get('integrated_nether', True) == (not nether)
            old = ('large_oceans' if ocean else 'hadal') + nether
            assert 'terra:' + old in keys
            old_world = read('terra/worldgen/world_preset/' + old)['dimensions']['minecraft:overworld']
            assert old_world['generator']['biome_source']['terrain']['generation'] == 11
            assert 'mountains' not in old_world['generator']['biome_source']['terrain']
            assert not old_world['generator']['biome_source'].get('ascension', False)
    for suffix in ('', '_320', '_384', '_448', '_512', '_vanilla'):
        for name, height in [('ascension_compact', 2800), ('ascension', 4064), ('hadal', 2352)]:
            dimension = read('terra/dimension_type/' + name + suffix)
            assert dimension['min_y'] == -2032
            assert dimension['height'] == dimension['logical_height'] == height
            assert dimension['has_skylight'] and not dimension['has_ceiling']
    assert jar.testzip() is None
print('Ascension and Hadal preset, dimension and archive checks passed')
