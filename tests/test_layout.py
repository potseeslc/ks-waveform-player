import json
import unittest
from layout import render, root

class LayoutTest(unittest.TestCase):
    def test_card(self):
        source=(root/'assets/cards/stream.json').read_text()
        self.assertEqual(render(),source)
        self.assertLess(len(source.encode()),65536)
        self.assertNotIn("/details",source)
        self.assertEqual(json.loads(source)["tap"], {"action":"none"})
        wide,tall=json.loads(source)['child']['children']
        self.assertEqual([wide['type'],tall['type']],['row','column'])
        for layout in (wide,tall):
            icon,native,proxy,retry,tip,panel=layout['children'][0]['children']
            self.assertEqual({**native, 'visible': native['visible'].replace('coverRetry !=', 'coverRetry ==')}, retry)
            self.assertIn('Double-tap',tip['child']['text'])
            self.assertIn('data.tip.show',tip['visible'])
            self.assertNotIn('tap',tip)
            self.assertNotIn('double_tap',tip)
            self.assertIn('data.panel.mode',icon['visible'])
            self.assertEqual(panel['height'],native['height'])
            self.assertEqual(proxy["fit"],"cover")
            self.assertEqual(proxy['src'],'=source.attributes.entity_picture')
            self.assertIn('media_title == player.title',proxy['visible'])
            self.assertIn('player.artwork == null',proxy['visible'])
            self.assertIn('media_artist == player.artist',proxy['visible'])
            controls=layout['children'][1]['children'][-1]
            self.assertEqual(controls['gap'],0)
            self.assertEqual([b['flex'] for b in controls['children']],[1]*5)
            self.assertEqual(native['src'],'=player.artwork')
            self.assertEqual(proxy['height'],native['width'])

    def test_templates(self):
        manifest=json.loads((root/'kiosk-satellite-plugin.json').read_text())
        for tile in manifest['dashboard']['templates']:
            template=json.loads((root/'assets'/tile['template']).read_text())
            card=template['views'][0]['sections'][0]['cards'][0]
            self.assertNotIn('entity',card)
            self.assertEqual(template['slots'],{})
            self.assertTrue(card['bleed'])
            if tile['template'].endswith('small.json'):
                self.assertTrue(card['compact'])
            self.assertEqual(card["tap_action"], {"action":"none"})
