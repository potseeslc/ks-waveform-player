// Run swift docs/Icon.swift from the project root to regenerate assets/icon.png.
import AppKit
let image = NSBitmapImageRep(bitmapDataPlanes:nil, pixelsWide:256,pixelsHigh:256,
    bitsPerSample:8,samplesPerPixel:4,hasAlpha:true,isPlanar:false,
    colorSpaceName:.deviceRGB,bytesPerRow:0,bitsPerPixel:0)!
NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep:image)
let bounds = NSRect(x:0,y:0,width:256,height:256)
let frame = NSBezierPath(roundedRect:bounds,xRadius:54,yRadius:54)
func rgb(_ r:CGFloat,_ g:CGFloat,_ b:CGFloat)->NSColor {
    NSColor(deviceRed:r/255,green:g/255,blue:b/255,alpha:1)
}
NSGradient(starting:rgb(51,24,53),ending:rgb(21,14,36))!.draw(in:frame,angle:-60)
let pulse = NSBezierPath()
for (i, height) in [28,64,44,102,148,98,72,46,22].enumerated() {
    let bar = NSRect(x:31+i*22,y:128-height/2,width:16,height:height)
    pulse.appendRoundedRect(bar,xRadius:8,yRadius:8)
}
NSGradient(starting:rgb(255,94,112),ending:rgb(255,205,102))!.draw(in:pulse,angle:0)
try image.representation(using:.png,properties:[:])!.write(to:URL(fileURLWithPath:"assets/icon.png"))
