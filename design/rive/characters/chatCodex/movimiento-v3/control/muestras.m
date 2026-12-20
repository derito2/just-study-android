#import <AVFoundation/AVFoundation.h>
#import <ImageIO/ImageIO.h>
#import <unistd.h>
int main(int argc,char **argv){@autoreleasepool{
for(int k=1;k<argc;k++){
 AVURLAsset *a=[AVURLAsset URLAssetWithURL:[NSURL fileURLWithPath:@(argv[k])] options:nil];
 AVAssetImageGenerator *g=[AVAssetImageGenerator assetImageGeneratorWithAsset:a];
 g.maximumSize=CGSizeMake(800,972);
 g.requestedTimeToleranceAfter=kCMTimeZero;g.requestedTimeToleranceBefore=kCMTimeZero;
 double len=CMTimeGetSeconds(a.duration);
 for(int i=0;i< 9;i++)@autoreleasepool{
 double t=i*.23;
 NSError *err=nil;
 CGImageRef p=[g copyCGImageAtTime:CMTimeMakeWithSeconds(t,600) actualTime:nil error:&err];
 if(!p){NSLog(@"%@",err);return 1;}
 NSString *s=[NSString stringWithFormat:@"control/clip%d-%02d.png",k,i];
 CGImageDestinationRef dst=CGImageDestinationCreateWithURL((__bridge CFURLRef)[NSURL fileURLWithPath:s],CFSTR("public.png"),1,NULL);
 CGImageDestinationAddImage(dst,p,NULL);CGImageDestinationFinalize(dst);CFRelease(dst);CGImageRelease(p);
 if(k==1)usleep(33333);
 }
}
}}
