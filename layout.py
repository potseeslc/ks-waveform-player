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
    # The host owns scrolling, hit testing and fling cancellation inside the clip.
    jump=dict(action='navigate',navigation_path="='ks://plugin/ks-stream-player/choose/' + item.key")
    def truncate(field, ratio):
        # Vector text has no intrinsic overflow policy. Leave room for the play glyph.
        n=f"max(3, floor((box.w - 35) / (rh * {ratio} * 0.64)))"
        return f"=len(item.{field}) > {n} ? slice(item.{field}, 0, {n} - 1) + '…' : item.{field}"
    queue=dict(type='vector',flex=1,visible='=len(data.panel.rows ?? []) > 0',
        **{'let':{'rh':'=clamp(side * 0.202, 52, 92)'}},
        ops=[dict(type='group',name='upnext',clip=dict(x=0,y=0,w='=box.w',h='=box.h'),
            scroll=dict(axis='y',height='=len(data.panel.rows) * rh'),
            ops=[dict(type='repeat',items='=data.panel.rows',ops=[
                dict(type='icon',cx=12,cy='=(index + 0.5) * rh',size=19,icon='mdi:play',
                     fill="=alpha(color('#FFFFFF'), item.key == '' ? 0 : 0.65)"),
                dict(type='text',x=29,y='=(index + 0.32) * rh',baseline='middle',
                     text=truncate('title',0.27),size='=rh * 0.27',fill='#FFFFFF'),
                dict(type='text',x=29,y='=(index + 0.68) * rh',baseline='middle',
                     text=truncate('artist',0.225),size='=rh * 0.225',fill="=alpha(color('#FFFFFF'), 0.7)"),
                dict(type='hit',x=0,y='=index * rh',w='=box.w',h='=rh',tap=jump)
            ])])])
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
            queue,words]))
    for block in art['children']:
        block['visible']="=data.panel.mode != 'lyrics' && data.panel.mode != 'queue' && ("+block.get('visible','=true')[1:]+")"
    # Kiosk loads an image once per URL. A second slot mounts a fresh
    # image after a confirmed retry, even when the URL hasn't changed.
    native = art['children'][1]
    retry = native.copy()
    native['visible'] += " && data.stream.coverRetry != true"
    retry['visible'] += " && data.stream.coverRetry == true"
    art['children'].append(retry)
    # Keep it inside the artwork, away from scrubbing and both scroll panels.
    art['children'].append(dict(type='box',align='bottom',width=f'=min(310, ({height[1:]}) - 20)',
        margin=10,padding=10,radius=16,fill="=alpha(color('#000000'), 0.82)",
        visible="=config.bleed && data.tip.show == true && data.panel.mode != 'lyrics' && data.panel.mode != 'queue'",
        opacity="=data.tip.fade == true ? 0 : 0.99",animate=300,
        child=dict(type='text',text="=data.tip.shortcut == true ? 'Double-tap the cover to exit. Tap the floating cover to return.' : 'Double-tap the cover to exit. Quick Controls → Screensaver to return.'",
                   size=14,align='center',color='#FFFFFF',max_lines=4)))
    art['children'].append(panel)

def render():
    card = json.loads((root / "src/layout.json").read_text())
    wide = card["child"]
    add_panel(wide["children"][0])
    # Use equal flexible slots for the five controls. Kiosk constrains the
    # inner 48dp buttons on narrow cards instead of clipping the last one.
    tools = wide["children"][1]["children"][-1]
    tools["gap"] = 0
    for i,button in enumerate(tools["children"]):
        tools["children"][i] = dict(type="box", flex=1, align="center",
                                    visible=button.pop("visible","=true"), child=button)
    tall = copy.deepcopy(wide)
    wide["visible"] = "=!config.bleed || data.layout.portrait != true"
    tall.update(type="column", visible="=config.bleed && data.layout.portrait == true",
                justify="center", align="stretch", gap=12)
    for block in tall["children"]:
        block.pop("flex")
    tall["children"][0]["align"] = "center"
    card["child"] = {"type":"stack", "visible":"=data.stream.allowed == true", "children":[wide,tall]}
    return json.dumps(card, indent=1) + "\n"

if __name__ == "__main__":
    (root / "assets/cards/stream.json").write_text(render())
