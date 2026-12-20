"""Build both orientations from one card. KS requires literal block types."""
import copy
import json
from pathlib import Path

root = Path(__file__).resolve().parent
def action(command):
    return dict(action='navigate', navigation_path='ks://plugin/ks-stream-player/'+command)

def add_panel(art):
    height=art['height']
    def label(text, size, opacity=1, **extra):
        return dict(type='text', text=text, size=size, color='#FFFFFF', opacity=opacity,
                    max_lines=1, **extra)
    def button(cmd, icon, visible='=true'):
        return dict(type='box',width=44,height=44,align='center',visible=visible,
                    tap=action(cmd),child=dict(type='icon',icon='mdi:'+icon,size=24,color='#FFFFFF'))
    header=dict(type='row',align='center',children=[
        label("=data.panel.mode == 'queue' ? 'Up next' : 'Lyrics'",'=min(26, max(15, side * 0.055))',weight='bold',flex=1),
        button('prevpage','chevron-left','=data.panel.prev == true'),
        button('nextpage','chevron-right','=data.panel.next == true'),
        button('cover','close')])
    note=label('=data.panel.note',17,0.8,align='center',tap=action('retry'),visible='=data.panel.note != null')
    note['max_lines']=4
    rows=[]
    for i in range(4):
        rows.append(dict(type='box',flex=1,align='center',visible=f'=len(data.panel.rows) > {i}',
            tap=action('choose'+str(i)), **{'let':{'song':f'=data.panel.rows[{i}]'}},
            child=dict(type='row',align='center',gap=10,children=[
                dict(type='icon',icon='mdi:play',size=20,color='#FFFFFF',opacity=0.65),
                dict(type='column',align='stretch',justify='center',flex=1,children=[
                    label('=song.title','=clamp(side * 0.052, 14, 25)',weight='medium'),
                    label('=song.artist','=clamp(side * 0.042, 12, 20)',0.7,visible="=side >= 250 && song.artist != ''")])])))
    lyrics=[]
    for i in range(3):
        line=label(f"=data.panel.lines[start + {i}] ?? ''",'=clamp(side * 0.058, 14, 30)',
                   f'=data.panel.times == null || start + {i} == active_line ? 1 : 0.52',
                   align='center',weight='medium')
        line['max_lines']=3
        lyrics.append(dict(type='box',align='center',flex=1,child=line))
    words=dict(type='column',align='stretch',flex=1,visible='=data.panel.lines != null',
        children=lyrics,**{'let':{
        'active_line':'=max(0, count(data.panel.times ?? [], t => t <= (player.position ?? 0)) - 1)',
        'start':'=max(0, min(active_line - 1, len(data.panel.lines) - 3))'}})
    panel=dict(type='box',height=height,width=height,align='center',radius=18,
        fill="=alpha(color('#000000'), 0.22)",padding='=side < 260 ? 6 : 14',
        visible="=data.panel.mode == 'lyrics' || data.panel.mode == 'queue'",
        **{'let':{'side':height}},
        child=dict(type='column',align='stretch',children=[header,
            dict(type='box',flex=1,align='center',visible='=data.panel.note != null',child=note),
            *rows,words]))
    for block in art['children']:
        block['visible']="=data.panel.mode != 'lyrics' && data.panel.mode != 'queue' && ("+block.get('visible','=true')[1:]+")"
    art['children'].append(panel)

def render():
    card = json.loads((root / "src/layout.json").read_text())
    wide = card["child"]
    add_panel(wide["children"][0])
    tall = copy.deepcopy(wide)
    wide["visible"] = "=!config.bleed || data.layout.portrait != true"
    tall.update(type="column", visible="=config.bleed && data.layout.portrait == true",
                justify="center", align="stretch", gap=12)
    for block in tall["children"]:
        block.pop("flex")
    tall["children"][0]["align"] = "center"
    card["child"] = {"type":"stack", "children":[wide,tall]}
    return json.dumps(card, indent=1) + "\n"

if __name__ == "__main__":
    (root / "assets/cards/stream.json").write_text(render())
