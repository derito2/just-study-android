#import <AVFoundation/AVFoundation.h>
#import <ImageIO/ImageIO.h>
#import <unistd.h>
int main(int argc,char **argv){@autoreleasepool{
for(int k=1;k<argc;k++){
 AVURLAsset *a=[AVURLAsset URLAssetWithURL:[NSURL fileURLWithPath:@(argv[k])] options:nil];
 AVAssetImageGenerator *g=[AVAssetImageGenerator assetImageGeneratorWithAsset:a];
 g.maximumSize=CGSizeMake(420,420);
 g.requestedTimeToleranceAfter=kCMTimeZero;g.requestedTimeToleranceBefore=kCMTimeZero;
 double len=CMTimeGetSeconds(a.duration);
 for(int i=0;i< (k==1?31:10);i++)@autoreleasepool{
 double t=k==1?i/30.:k==6?1.33+i*.15:k==7?i*.17:i*len/10;
 NSError *err=nil;
 CGImageRef p=[g copyCGImageAtTime:CMTimeMakeWithSeconds(t,600) actualTime:nil error:&err];
 if(!p){NSLog(@"%@",err);return 1;}
 NSString *s=[NSString stringWithFormat:@"estudio/%d-%02d.png",k,i];
 CGImageDestinationRef dst=CGImageDestinationCreateWithURL((__bridge CFURLRef)[NSURL fileURLWithPath:s],CFSTR("public.png"),1,NULL);
 CGImageDestinationAddImage(dst,p,NULL);CGImageDestinationFinalize(dst);CFRelease(dst);CGImageRelease(p);
 if(k==1)usleep(33333);
 }
}
}}
