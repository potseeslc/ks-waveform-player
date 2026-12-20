import json
import unittest
from layout import render, root

class LayoutTest(unittest.TestCase):
    def test_card(self):
        source=(root/'assets/cards/stream.json').read_text()
        self.assertEqual(render(),source)
        wide,tall=json.loads(source)['child']['children']
        self.assertEqual([wide['type'],tall['type']],['row','column'])
        for layout in (wide,tall):
            icon,native,proxy=layout['children'][0]['children']
            self.assertNotIn('visible',icon)
            self.assertEqual(proxy["fit"],"cover")
            self.assertEqual(proxy['src'],'=source.attributes.entity_picture')
            self.assertIn('media_title == player.title',proxy['visible'])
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
