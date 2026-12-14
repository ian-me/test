package core

import (
	"github.com/metacubex/mihomo/component/process"
	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/hub"
	"github.com/metacubex/mihomo/hub/executor"
)

type Resolver interface {
	Owner(proto int32, src string, sport int32, dst string, dport int32) string
}

func Start(home, config string, r Resolver) string {
	C.SetHomeDir(home)
	process.DefaultPackageNameResolver = func(m *C.Metadata) (string, error) {
		p := int32(6)
		if m.NetWork == C.UDP {
			p = 17
		}
		return r.Owner(p, m.SrcIP.String(), int32(m.SrcPort), m.DstIP.String(), int32(m.DstPort)), nil
	}
	if err := hub.Parse([]byte(config)); err != nil {
		return err.Error()
	}
	return ""
}

func Stop() { executor.Shutdown() }
