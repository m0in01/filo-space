//go:build !windows

package main

import "errors"

const hasTray = false

func startup(bool) error                                 { return errors.New("Windows only") }
func enabled() bool                                      { return false }
func tray(*host)                                         {}
func showError(string)                                   {}
func configure(*desktopOptions) (desktopOptions, string) { return desktopOptions{Opacity: 90}, "" }
